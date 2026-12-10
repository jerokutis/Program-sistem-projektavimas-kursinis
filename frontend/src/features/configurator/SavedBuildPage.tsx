import { useEffect, useState } from 'react'
import { calculateBuildBudget, euro } from './buildBudget'
import type { OrderReceipt } from '../orders/orderStatus'
import SubmitAssemblyOrder from './components/SubmitAssemblyOrder'
import {
    readSavedBuild,
    removeSavedBuild,
    restoreSavedParts,
    type PartId,
    type SelectedParts,
} from './savedBuild'

const partLabels: Record<PartId, string> = {
    motherboardId: 'Pagrindinė plokštė',
    processorId: 'Procesorius',
    memoryId: 'Operatyvioji atmintis (RAM)',
    graphicsCardId: 'Vaizdo plokštė',
    storageId: 'SSD diskas',
    caseId: 'Korpusas',
    coolerId: 'Procesoriaus aušintuvas',
    powerSupplyId: 'Maitinimo blokas',
}

type SavedBuildPageProps = {
    companyId: string
    companyName: string
    onOpen: (parts: SelectedParts, budget: string) => void
    onBack: () => void
}

export default function SavedBuildPage({
                                           companyId,
                                           companyName,
                                           onOpen,
                                           onBack,
                                       }: SavedBuildPageProps) {
    const [savedBuild] = useState(() => readSavedBuild(companyId))
    const [catalog, setCatalog] = useState<Awaited<
        ReturnType<typeof restoreSavedParts>
    > | null>(null)
    const [failed, setFailed] = useState(false)
    const [showOrder, setShowOrder] = useState(false)
    const [receipt, setReceipt] = useState<OrderReceipt | null>(null)
    const [cleanupFailed, setCleanupFailed] = useState(false)

    useEffect(() => {
        if (!savedBuild) return

        const controller = new AbortController()

        restoreSavedParts(companyId, savedBuild.parts, controller.signal)
            .then((result) => {
                if (!controller.signal.aborted) setCatalog(result)
            })
            .catch(() => {
                if (!controller.signal.aborted) setFailed(true)
            })

        return () => controller.abort()
    }, [companyId, savedBuild])

    const partIds = Object.keys(catalog?.selectedParts ?? {}) as PartId[]
    const savedCount = Object.values(savedBuild?.parts ?? {}).filter((id) => id > 0).length
    const { totalCents, budgetCents, validBudget, overBudget, balance } =
        calculateBuildBudget(catalog?.selectedParts ?? {}, savedBuild?.budget ?? '')

    const canOrder = validBudget && partIds.length === Object.keys(partLabels).length

    function finishOrder(order: OrderReceipt) {
        setReceipt(order)
        setShowOrder(false)

        if (savedBuild) {
            try {
                removeSavedBuild(companyId, savedBuild)
            } catch {
                setCleanupFailed(true)
            }
        }
    }

    return (
        <main>
            <h1>Išsaugotos komplektacijos</h1>
            <section className="budget-summary" aria-labelledby="saved-company">
                <h2 id="saved-company">{companyName}</h2>

                {receipt && (
                    <>
                        <p role="status">
                            Užsakymas Nr. {receipt.id} pateiktas tiekėjui.
                            Dalių kaina {euro.format(receipt.totalPrice)}.
                        </p>
                        {cleanupFailed && (
                            <p role="alert">Naršyklėje nepavyko pašalinti išsaugotos komplektacijos.</p>
                        )}
                        <button type="button" onClick={onBack}>
                            Rinktis komponentus
                        </button>
                    </>
                )}

                {!receipt && !savedBuild && (
                    <>
                        <p>Šiam tiekėjui dar neturi išsaugotos komplektacijos.</p>
                        <button type="button" onClick={onBack}>
                            Rinktis komponentus
                        </button>
                    </>
                )}

                {savedBuild && !receipt && (
                    <>
                        <p>Išsaugota {savedCount} iš {Object.keys(partLabels).length} dalių</p>
                        {validBudget && <p>Biudžetas · {euro.format(budgetCents / 100)}</p>}

                        {!catalog && !failed && <p role="status">Kraunami komponentai…</p>}
                        {failed && (
                            <p role="alert">Nepavyko gauti katalogo. Atnaujink puslapį.</p>
                        )}

                        {catalog && (
                            <>
                                {partIds.length > 0 && (
                                    <>
                                        <p className="live-total">
                                            {catalog.missingCount > 0
                                                ? 'Prieinamų dalių suma'
                                                : 'Pasirinktų dalių kaina'}{' '}
                                            <strong>{euro.format(totalCents / 100)}</strong>
                                        </p>

                                        {validBudget && catalog.missingCount === 0 && (
                                            <div className="budget-meter" data-over={overBudget}>
                                                <progress
                                                    aria-label="Panaudotas biudžetas"
                                                    max={budgetCents}
                                                    value={Math.min(totalCents, budgetCents)}
                                                />
                                                <p>{balance}</p>
                                            </div>
                                        )}

                                        <ul>
                                            {partIds.map((partId) => {
                                                const item = catalog.selectedParts[partId]
                                                if (!item) return null

                                                return (
                                                    <li key={partId}>
                                                        <strong>{partLabels[partId]}</strong> · {item.name} ·{' '}
                                                        {euro.format(item.price)}
                                                    </li>
                                                )
                                            })}
                                        </ul>
                                    </>
                                )}

                                {catalog.missingCount > 0 && (
                                    <p>
                                        Kataloge nebėra {catalog.missingCount} išsaugotų komponentų.
                                    </p>
                                )}

                                <div className="order-actions">
                                    <button
                                        type="button"
                                        disabled={partIds.length === 0}
                                        onClick={() => onOpen(catalog.selectedParts, savedBuild.budget)}
                                    >
                                        Redaguoti
                                    </button>
                                    <button
                                        type="button"
                                        className="order-primary"
                                        disabled={!canOrder}
                                        onClick={() => setShowOrder(true)}
                                    >
                                        Užsakyti
                                    </button>
                                </div>

                                {!canOrder && (
                                    <p>Užsakymui reikia visų 8 dalių ir galiojančio biudžeto.</p>
                                )}

                                {showOrder && (
                                    <SubmitAssemblyOrder
                                        companyId={companyId}
                                        parts={savedBuild.parts}
                                        budget={budgetCents / 100}
                                        totalCents={totalCents}
                                        onCancel={() => setShowOrder(false)}
                                        onSubmitted={finishOrder}
                                    />
                                )}
                            </>
                        )}
                    </>
                )}
            </section>
        </main>
    )
}
