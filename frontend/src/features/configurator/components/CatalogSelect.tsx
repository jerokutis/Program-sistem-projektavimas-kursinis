import useCatalogOptions from '../hooks/useCatalogOptions'

import type { CatalogItem } from '../savedBuild'

type CatalogSelectProps<T extends CatalogItem> = {
    id: string
    label: string
    placeholder: string
    emptyMessage: string
    url: string
    selectedItem?: CatalogItem | null
    onChange: (item: T | null) => void
    describe: (item: T) => string
}

const euro = new Intl.NumberFormat('lt-LT', {
    style: 'currency',
    currency: 'EUR',
})

export default function CatalogSelect<T extends CatalogItem>({
                                                                 id,
                                                                 label,
                                                                 placeholder,
                                                                 emptyMessage,
                                                                 url,
                                                                 selectedItem,
                                                                 onChange,
                                                                 describe,
                                                             }: CatalogSelectProps<T>) {
    const catalog = useCatalogOptions<T>(url)

    if (catalog.status === 'loading') {
        return <p>{label} – kraunama...</p>
    }

    if (catalog.status === 'error') {
        return <p role="alert">{label} – nepavyko gauti sąrašo.</p>
    }

    const retainedItem =
        selectedItem && !catalog.items.some((item) => item.id === selectedItem.id)
            ? selectedItem
            : null

    if (catalog.items.length === 0 && !retainedItem) {
        return <p>{emptyMessage}</p>
    }

    return (
        <div>
            <label htmlFor={id}>{label}</label>
            <select
                id={id}
                value={selectedItem ? String(selectedItem.id) : ''}
                onChange={(event) => {
                    const id = event.target.value
                    const item = catalog.items.find((option) => String(option.id) === id)
                    onChange(item ?? null)
                }}
            >
                <option value="">{placeholder}</option>
                {retainedItem && (
                    <option value={retainedItem.id} disabled>
                        {retainedItem.name} · nebeatitinka filtrų
                    </option>
                )}
                {catalog.items.map((item) => (
                    <option key={item.id} value={item.id}>
                        {item.name} · {describe(item)} · {euro.format(item.price)}
                    </option>
                ))}
            </select>
        </div>
    )
}
