import { useState, type FormEvent } from 'react'
import {
    categoryKeys,
    productCategories,
    type ProductCategory,
} from './productCategories'

type SupplierProductFormProps = {
    companyId: string
    authorization: string
    initialCategory: ProductCategory
    onCancel: () => void
    onCreated: (category: ProductCategory) => void
}

export default function SupplierProductForm({
                                                companyId,
                                                authorization,
                                                initialCategory,
                                                onCancel,
                                                onCreated,
                                            }: SupplierProductFormProps) {
    const [category, setCategory] = useState(initialCategory)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')
    const fields = productCategories[category].fields

    async function createProduct(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        if (busy) return

        const formData = new FormData(event.currentTarget)
        const product: Record<string, string | number | string[]> = {
            name: String(formData.get('name') ?? '').trim(),
            price: Number(formData.get('price')),
        }

        if (!product.name) {
            setError('Įvesk prekės pavadinimą.')
            return
        }

        for (const field of fields) {
            const value = String(formData.get(field.name) ?? '').trim()

            if (field.kind === 'checkboxes') {
                const choices = formData.getAll(field.name).map(String)
                if (choices.length === 0) {
                    setError('Pasirink bent vieną palaikomą SSD sąsają.')
                    return
                }
                product[field.name] = choices
            } else if (field.kind === 'sockets') {
                const sockets = value
                    .split(',')
                    .map((socket) => socket.trim())
                    .filter(Boolean)
                if (
                    sockets.length === 0 ||
                    sockets.some((socket) => socket.length > 30)
                ) {
                    setError('Įvesk lizdus iki 30 simbolių, atskirtus kableliais.')
                    return
                }
                product[field.name] = sockets
            } else if (field.kind === 'integer') {
                product[field.name] = Number(value)
            } else {
                if (!value) {
                    setError(`Užpildyk lauką „${field.label}“.`)
                    return
                }
                product[field.name] = value
            }
        }

        setBusy(true)
        setError('')

        try {
            const response = await fetch(`/api/companies/${companyId}/${category}`, {
                method: 'POST',
                headers: {
                    Authorization: authorization,
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(product),
            })
            if (!response.ok) {
                const failure: { message?: string } | null = await response
                    .json()
                    .catch(() => null)
                throw new Error(failure?.message || 'Nepavyko pridėti prekės.')
            }
            onCreated(category)
        } catch (cause) {
            setError(
                cause instanceof Error && !(cause instanceof TypeError)
                    ? cause.message
                    : 'Nepavyko susisiekti su serveriu.',
            )
        } finally {
            setBusy(false)
        }
    }

    return (
        <form className="supplier-form" onSubmit={createProduct}>
            <h2>Nauja prekė</h2>

            <label htmlFor="new-product-category">Prekės tipas</label>
            <select
                id="new-product-category"
                value={category}
                disabled={busy}
                onChange={(event) => {
                    setCategory(event.target.value as ProductCategory)
                    setError('')
                }}
            >
                {categoryKeys.map((key) => (
                    <option key={key} value={key}>
                        {productCategories[key].label}
                    </option>
                ))}
            </select>

            <label htmlFor="new-product-name">Pavadinimas</label>
            <input
                id="new-product-name"
                name="name"
                disabled={busy}
                maxLength={100}
                required
            />

            <label htmlFor="new-product-price">Pardavimo kaina (€)</label>
            <input
                id="new-product-price"
                name="price"
                type="number"
                min="0.01"
                max="99999999.99"
                step="0.01"
                disabled={busy}
                required
            />

            <fieldset
                key={category}
                className="product-fields"
                disabled={busy}
                aria-label="Prekės parametrai"
            >
                {fields.map((field) => {
                    const id = `new-product-${field.name}`
                    if (field.kind === 'checkboxes') {
                        return (
                            <fieldset key={field.name} className="product-options">
                                <legend>{field.label}</legend>
                                {field.options.map((option) => (
                                    <label key={option.value}>
                                        <input
                                            type="checkbox"
                                            name={field.name}
                                            value={option.value}
                                        />
                                        {option.label}
                                    </label>
                                ))}
                            </fieldset>
                        )
                    }

                    return (
                        <div className="product-field" key={field.name}>
                            <label htmlFor={id}>{field.label}</label>
                            {field.kind === 'select' && (
                                <select id={id} name={field.name} required>
                                    <option value="">Pasirink sąsają</option>
                                    {field.options.map((option) => (
                                        <option key={option.value} value={option.value}>
                                            {option.label}
                                        </option>
                                    ))}
                                </select>
                            )}
                            {field.kind === 'integer' && (
                                <input
                                    id={id}
                                    name={field.name}
                                    type="number"
                                    min="1"
                                    max="2147483647"
                                    step="1"
                                    required
                                />
                            )}
                            {field.kind === 'text' && (
                                <input id={id} name={field.name} maxLength={30} required />
                            )}
                            {field.kind === 'sockets' && (
                                <input
                                    id={id}
                                    name={field.name}
                                    placeholder="Pvz., AM5, LGA1700"
                                    required
                                />
                            )}
                        </div>
                    )
                })}
            </fieldset>

            {error && <p role="alert">{error}</p>}
            <div className="supplier-actions">
                <button type="submit" disabled={busy}>
                    Išsaugoti prekę
                </button>
                <button
                    type="button"
                    className="order-cancel"
                    disabled={busy}
                    onClick={onCancel}
                >
                    Atšaukti
                </button>
            </div>
        </form>
    )
}
