type ProductOption = {
    value: string
    label: string
}

type ProductField = {
    name: string
    label: string
} & (
    | { kind: 'text' | 'integer' | 'sockets' }
    | { kind: 'select' | 'checkboxes'; options: ProductOption[] }
    )

const storageOptions: ProductOption[] = [
    { value: 'SATA_2_5', label: 'SATA 2,5″' },
    { value: 'M2_2280_PCIE', label: 'M.2 2280 PCIe' },
]

const socket: ProductField = {
    name: 'socket',
    label: 'Procesoriaus lizdas',
    kind: 'text',
}
const memoryType: ProductField = {
    name: 'memoryType',
    label: 'Atminties tipas',
    kind: 'text',
}
const powerConsumption: ProductField = {
    name: 'powerConsumptionW',
    label: 'Energijos sąnaudos (W)',
    kind: 'integer',
}
const capacity: ProductField = {
    name: 'capacityGb',
    label: 'Talpa (GB)',
    kind: 'integer',
}

export const productCategories = {
    processors: {
        label: 'Procesoriai',
        fields: [socket, powerConsumption],
    },
    motherboards: {
        label: 'Pagrindinės plokštės',
        fields: [
            socket,
            memoryType,
            {
                name: 'supportedStorageTypes',
                label: 'Palaikomos SSD sąsajos',
                kind: 'checkboxes',
                options: storageOptions,
            },
        ],
    },
    memories: {
        label: 'Operatyvioji atmintis (RAM)',
        fields: [memoryType, capacity],
    },
    'graphics-cards': {
        label: 'Vaizdo plokštės',
        fields: [
            { name: 'lengthMm', label: 'Ilgis (mm)', kind: 'integer' },
            powerConsumption,
        ],
    },
    storages: {
        label: 'SSD diskai',
        fields: [
            {
                name: 'interfaceType',
                label: 'SSD sąsaja',
                kind: 'select',
                options: storageOptions,
            },
            capacity,
        ],
    },
    'power-supplies': {
        label: 'Maitinimo blokai',
        fields: [{ name: 'wattage', label: 'Galia (W)', kind: 'integer' }],
    },
    coolers: {
        label: 'Procesoriaus aušintuvai',
        fields: [
            { name: 'supportedSockets', label: 'Palaikomi lizdai', kind: 'sockets' },
            { name: 'heightMm', label: 'Aukštis (mm)', kind: 'integer' },
        ],
    },
    cases: {
        label: 'Korpusai',
        fields: [
            {
                name: 'maxGpuLengthMm',
                label: 'Didžiausias vaizdo plokštės ilgis (mm)',
                kind: 'integer',
            },
            {
                name: 'maxCoolerHeightMm',
                label: 'Didžiausias aušintuvo aukštis (mm)',
                kind: 'integer',
            },
        ],
    },
} satisfies Record<string, { label: string; fields: ProductField[] }>

export type ProductCategory = keyof typeof productCategories
export const categoryKeys = Object.keys(productCategories) as ProductCategory[]
