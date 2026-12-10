export type CatalogItem = {
    id: number
    name: string
    price: number
}

const emptyBuild = {
    motherboardId: 0,
    processorId: 0,
    memoryId: 0,
    graphicsCardId: 0,
    storageId: 0,
    caseId: 0,
    coolerId: 0,
    powerSupplyId: 0,
}

type BuildParts = typeof emptyBuild
export type PartId = keyof BuildParts
export type SelectedParts = Partial<Record<PartId, CatalogItem | null>>

type SavedBuild = {
    parts: BuildParts
    budget: string
}

const catalogByPart: Record<PartId, string> = {
    motherboardId: 'motherboards',
    processorId: 'processors',
    memoryId: 'memories',
    graphicsCardId: 'graphics-cards',
    storageId: 'storages',
    caseId: 'cases',
    coolerId: 'coolers',
    powerSupplyId: 'power-supplies',
}

const partIds = Object.keys(catalogByPart) as PartId[]

function storageKey(companyId: string) {
    return `kompiuteriu-sistema:komplektacija:v1:${companyId}`
}

function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value)
}

export function getPartIds(selectedParts: SelectedParts): BuildParts {
    const parts: BuildParts = { ...emptyBuild }

    for (const partId of partIds) {
        parts[partId] = selectedParts[partId]?.id ?? 0
    }

    return parts
}

function parseSavedBuild(raw: string | null): SavedBuild | null {
    if (raw === null) {
        return null
    }

    const data: unknown = JSON.parse(raw)
    if (!isRecord(data) || typeof data.budget !== 'string' || !isRecord(data.parts)) {
        return null
    }

    const parts: BuildParts = { ...emptyBuild }
    for (const partId of partIds) {
        const id = data.parts[partId]
        if (typeof id !== 'number' || !Number.isSafeInteger(id) || id < 0) {
            return null
        }
        parts[partId] = id
    }

    return { parts, budget: data.budget }
}

export function readSavedBuild(companyId: string): SavedBuild | null {
    try {
        return parseSavedBuild(window.localStorage.getItem(storageKey(companyId)))
    } catch {
        return null
    }
}

export function writeSavedBuild(companyId: string, build: SavedBuild) {
    window.localStorage.setItem(storageKey(companyId), JSON.stringify(build))
}

export function removeSavedBuild(companyId: string, submittedBuild: SavedBuild) {
    const key = storageKey(companyId)
    const currentBuild = parseSavedBuild(window.localStorage.getItem(key))
    if (currentBuild?.budget === submittedBuild.budget
        && partIds.every((partId) => currentBuild.parts[partId] === submittedBuild.parts[partId])) {
        window.localStorage.removeItem(key)
    }
}

export async function restoreSavedParts(
    companyId: string,
    parts: BuildParts,
    signal: AbortSignal,
) {
    const requestedParts = partIds.filter((partId) => parts[partId] > 0)

    const matches = await Promise.all(
        requestedParts.map(async (partId) => {
            const response = await fetch(
                `/api/companies/${companyId}/${catalogByPart[partId]}`,
                { signal, cache: 'no-store' },
            )
            if (!response.ok) {
                throw new Error('Nepavyko gauti katalogo duomenų.')
            }

            const catalog: CatalogItem[] = await response.json()
            const item = catalog.find((entry) => entry.id === parts[partId])
            return { partId, item }
        }),
    )

    const selectedParts: SelectedParts = {}
    let missingCount = 0

    for (const { partId, item } of matches) {
        if (item) {
            selectedParts[partId] = item
        } else {
            missingCount++
        }
    }

    return { selectedParts, missingCount }
}
