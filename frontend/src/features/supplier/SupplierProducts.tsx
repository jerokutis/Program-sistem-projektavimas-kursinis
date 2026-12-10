import { useEffect, useState } from 'react'
import { euro } from '../configurator/buildBudget'
import {
    categoryKeys,
    productCategories,
    type ProductCategory,
} from './productCategories'
import SupplierProductForm from './SupplierProductForm'

type SupplierProductsProps = {
    companyId: string
    authorization: string
    canManage: boolean
}

type Product = {
    id: number
    name: string
    price: number
    published?: boolean
} & Record<string, unknown>

type ProductListProps = SupplierProductsProps & {
    category: ProductCategory
}

function ProductList({
                         companyId,
                         category,
                         authorization,
                         canManage,
                     }: ProductListProps) {
    const [products, setProducts] = useState<Product[] | null>(null)
    const [error, setError] = useState('')
    const [busy, setBusy] = useState(false)
    const isGraphicsCard = category === 'graphics-cards'
    const companyUrl = `/api/companies/${companyId}`
    const url = isGraphicsCard
        ? `${companyUrl}/management/graphics-cards`
        : `${companyUrl}/${category}`
    const fields = productCategories[category].fields

    useEffect(() => {
        const controller = new AbortController()

        async function loadProducts() {
            try {
                const response = await fetch(url, {
                    headers: { Authorization: authorization },
                    signal: controller.signal,
                    cache: 'no-store',
                })
                if (!response.ok) throw new Error()

                const items: Product[] = await response.json()
                if (!controller.signal.aborted) setProducts(items)
            } catch {
                if (!controller.signal.aborted)
                    setError('Nepavyko gauti prekių sąrašo.')
            }
        }

        void loadProducts()
        return () => controller.abort()
    }, [authorization, url])

    async function changeProduct(product: Product, action: 'publish' | 'delete') {
        if (!canManage || busy || (action === 'publish' && !isGraphicsCard)) return
        if (action === 'delete' && !window.confirm(`Ištrinti „${product.name}“?`))
            return

        const path = `${companyUrl}/management/${category}/${product.id}`
        setBusy(true)
        setError('')

        try {
            const response = await fetch(
                action === 'publish' ? `${path}/publish` : path,
                {
                    method: action === 'publish' ? 'PUT' : 'DELETE',
                    headers: { Authorization: authorization },
                },
            )
            if (!response.ok) throw new Error()

            if (action === 'publish') {
                const updated: Product = await response.json()
                setProducts(
                    (current) =>
                        current?.map((item) => (item.id === updated.id ? updated : item)) ??
                        null,
                )
            } else {
                setProducts(
                    (current) =>
                        current?.filter((item) => item.id !== product.id) ?? null,
                )
            }
        } catch {
            setError(action === 'delete' ? 'Nepavyko ištrinti prekės.' : 'Nepavyko paskelbti vaizdo plokštės.')
        } finally {
            setBusy(false)
        }
    }

    return (
        <section aria-label="Prekių sąrašas">
            {error && <p role="alert">{error}</p>}
            {!error && products === null && <p role="status">Kraunamos prekės…</p>}
            {products?.length === 0 && <p>Šioje kategorijoje prekių dar nėra.</p>}

            {products?.map((product) => (
                <article className="supplier-card" key={product.id}>
                    <h3>{product.name}</h3>
                    <p>{euro.format(product.price)}</p>

                    <dl className="product-specs">
                        {fields.map((field) => {
                            const value = product[field.name]
                            if (value == null) return null

                            const values = Array.isArray(value) ? value : [value]
                            const display = values
                                .map((entry) => {
                                    if (field.kind === 'checkboxes' || field.kind === 'select') {
                                        return (
                                            field.options.find((option) => option.value === entry)
                                                ?.label ?? String(entry)
                                        )
                                    }
                                    return String(entry)
                                })
                                .join(', ')

                            return (
                                <div key={field.name}>
                                    <dt>{field.label}</dt>
                                    <dd>{display}</dd>
                                </div>
                            )
                        })}
                    </dl>

                    {isGraphicsCard && (
                        <p>{product.published ? 'Paskelbta' : 'Juodraštis'}</p>
                    )}
                    {canManage && (
                        <div className="supplier-actions">
                            {isGraphicsCard && !product.published && (
                                <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() => changeProduct(product, 'publish')}
                                >
                                    Paskelbti
                                </button>
                            )}
                            <button
                                type="button"
                                disabled={busy}
                                onClick={() => changeProduct(product, 'delete')}
                            >
                                Ištrinti
                            </button>
                        </div>
                    )}
                </article>
            ))}
        </section>
    )
}

export default function SupplierProducts({
                                             companyId,
                                             authorization,
                                             canManage,
                                         }: SupplierProductsProps) {
    const [category, setCategory] = useState<ProductCategory>('graphics-cards')
    const [creating, setCreating] = useState(false)
    const [listVersion, setListVersion] = useState(0)
    const [message, setMessage] = useState('')

    function productCreated(createdCategory: ProductCategory) {
        setCategory(createdCategory)
        setListVersion((current) => current + 1)
        setCreating(false)
        setMessage('Prekė pridėta.')
    }

    return (
        <section aria-label="Tiekėjo prekės">
            <div className="supplier-toolbar">
                <div className="product-field">
                    <label htmlFor="supplier-product-category">Prekių kategorija</label>
                    <select
                        id="supplier-product-category"
                        value={category}
                        onChange={(event) => {
                            setCategory(event.target.value as ProductCategory)
                            setMessage('')
                        }}
                    >
                        {categoryKeys.map((key) => (
                            <option key={key} value={key}>
                                {productCategories[key].label}
                            </option>
                        ))}
                    </select>
                </div>

                {canManage && !creating && (
                    <button
                        type="button"
                        onClick={() => {
                            setMessage('')
                            setCreating(true)
                        }}
                    >
                        Pridėti prekę
                    </button>
                )}
            </div>

            {canManage && creating && (
                <SupplierProductForm
                    companyId={companyId}
                    authorization={authorization}
                    initialCategory={category}
                    onCancel={() => setCreating(false)}
                    onCreated={productCreated}
                />
            )}

            {message && <p role="status">{message}</p>}
            <ProductList
                key={`${category}:${listVersion}`}
                companyId={companyId}
                authorization={authorization}
                canManage={canManage}
                category={category}
            />
        </section>
    )
}
