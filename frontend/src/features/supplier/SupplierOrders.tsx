import { useEffect, useState } from 'react'
import { euro } from '../configurator/buildBudget'
import {
    orderStatusLabel,
    type OrderReceipt,
    type OrderStatus,
} from '../orders/orderStatus'

type SupplierOrdersProps = {
    companyId: string
    authorization: string
    canManage: boolean
}

type OrderAction = Exclude<OrderStatus, 'NEW'> | 'COMPLETE'

const actionMessage: Record<OrderAction, string> = {
    APPROVED: 'Užsakymas priimtas. Laiškas išsiųstas (imitacija).',
    REJECTED: 'Užsakymas atmestas. Laiškas išsiųstas (imitacija).',
    COMPLETE: 'Kompiuteris surinktas. Laiškas išsiųstas (imitacija).',
}

type OrderPart = {
    category: string
    name: string
    price: number
}

type Order = OrderReceipt & {
    customerName: string
    customerEmail: string
    budget: number
    createdAt: string
    completedAt: string | null
    parts: OrderPart[]
}

const date = new Intl.DateTimeFormat('lt-LT', {
    dateStyle: 'short',
    timeStyle: 'short',
})

export default function SupplierOrders({
                                           companyId,
                                           authorization,
                                           canManage,
                                       }: SupplierOrdersProps) {
    const [orders, setOrders] = useState<Order[] | null>(null)
    const [refresh, setRefresh] = useState(0)
    const [showHistory, setShowHistory] = useState(false)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')
    const [notification, setNotification] = useState<{ text: string } | null>(null)
    const url = `/api/companies/${companyId}/management/orders`

    useEffect(() => {
        const controller = new AbortController()

        async function loadOrders() {
            try {
                const listUrl = showHistory ? url + '?history=true' : url
                const response = await fetch(listUrl, {
                    headers: { Authorization: authorization },
                    signal: controller.signal,
                    cache: 'no-store',
                })
                if (!response.ok) {
                    throw new Error('Nepavyko gauti įmonės užsakymų.')
                }

                const data: Order[] = await response.json()
                if (!controller.signal.aborted) {
                    setOrders(data)
                }
            } catch {
                if (!controller.signal.aborted) {
                    setError('Nepavyko gauti įmonės užsakymų.')
                }
            }
        }

        void loadOrders()
        return () => controller.abort()
    }, [authorization, refresh, showHistory, url])

    useEffect(() => {
        if (!notification) return

        const timeout = window.setTimeout(() => setNotification(null), 5000)
        return () => window.clearTimeout(timeout)
    }, [notification])

    function refreshOrders() {
        setError('')
        setOrders(null)
        setRefresh((current) => current + 1)
    }

    function showOrders(history: boolean) {
        if (history === showHistory) return

        setError('')
        setOrders(null)
        setShowHistory(history)
    }

    async function updateOrder(orderId: number, action: OrderAction) {
        if (!canManage || busy || showHistory) {
            return
        }

        setBusy(true)
        setError('')

        try {
            const completed = action === 'COMPLETE'
            const path = completed ? 'complete' : 'status'
            const response = await fetch(`${url}/${orderId}/${path}`, {
                method: 'PUT',
                headers: completed
                    ? { Authorization: authorization }
                    : { Authorization: authorization, 'Content-Type': 'application/json' },
                body: completed ? undefined : JSON.stringify({ status: action }),
            })
            if (!response.ok) {
                const failure: { message?: string } | null = await response
                    .json()
                    .catch(() => null)
                throw new Error(
                    failure?.message || 'Nepavyko pakeisti užsakymo būsenos.',
                )
            }

            if (completed || action === 'REJECTED') {
                setOrders((current) => current?.filter((item) => item.id !== orderId) ?? null)
            } else {
                const updated: OrderReceipt = await response.json()
                setOrders(
                    (current) =>
                        current?.map((order) =>
                            order.id === updated.id
                                ? { ...order, status: updated.status }
                                : order,
                        ) ?? null,
                )
            }
            setNotification({ text: actionMessage[action] })
        } catch (cause) {
            if (cause instanceof TypeError) {
                setError('Nepavyko susisiekti su serveriu.')
            } else {
                setError(
                    cause instanceof Error
                        ? cause.message
                        : 'Nepavyko pakeisti užsakymo būsenos.',
                )
            }
        } finally {
            setBusy(false)
        }
    }

    return (
        <section aria-label="Užsakymų sąrašas">

            <div className="supplier-toolbar">
                <div className="supplier-order-filter" role="group" aria-label="Užsakymų rodinys">
                    <button
                        type="button"
                        aria-pressed={!showHistory}
                        disabled={busy}
                        onClick={() => showOrders(false)}
                    >
                        Aktyvūs
                    </button>
                    <button
                        type="button"
                        aria-pressed={showHistory}
                        disabled={busy}
                        onClick={() => showOrders(true)}
                    >
                        Istorija
                    </button>
                </div>

                <button type="button" disabled={busy} onClick={refreshOrders}>
                    Atnaujinti užsakymus
                </button>
            </div>

            {error && <p role="alert">{error}</p>}
            {orders === null && !error && <p role="status">Užsakymai kraunami…</p>}
            {orders?.length === 0 && (
                <p>{showHistory ? 'Užsakymų istorija tuščia.' : 'Aktyvių užsakymų nėra.'}</p>
            )}

            {orders?.map((order) => (
                <article className="supplier-card" key={order.id}>
                    <h3>Užsakymas Nr. {order.id}</h3>
                    <p role="status">{order.completedAt ? 'Surinktas' : orderStatusLabel[order.status]}</p>
                    <p>Pateiktas · {date.format(new Date(order.createdAt))}</p>
                    {order.completedAt && <p>Užbaigtas · {date.format(new Date(order.completedAt))}</p>}
                    <p>
                        {order.customerName} · {order.customerEmail}
                    </p>
                    <p>
                        Dalių kaina {euro.format(order.totalPrice)} · biudžetas{' '}
                        {euro.format(order.budget)}
                    </p>
                    <ul>
                        {order.parts.map((part) => (
                            <li key={part.category}>
                                {part.category} · {part.name} · {euro.format(part.price)}
                            </li>
                        ))}
                    </ul>

                    {canManage && !showHistory && order.status === 'NEW' && (
                        <div className="supplier-actions">
                            <button
                                type="button"
                                disabled={busy}
                                onClick={() => updateOrder(order.id, 'APPROVED')}
                            >
                                Priimti
                            </button>
                            <button
                                type="button"
                                disabled={busy}
                                onClick={() => updateOrder(order.id, 'REJECTED')}
                            >
                                Atmesti
                            </button>
                        </div>
                    )}
                    {canManage && !showHistory && order.status === 'APPROVED' && (
                        <div className="supplier-actions">
                            <button
                                type="button"
                                disabled={busy}
                                onClick={() => updateOrder(order.id, 'COMPLETE')}
                            >
                                Pažymėti kaip surinktą
                            </button>
                        </div>
                    )}
                </article>
            ))}
            {notification && (
                <p className="supplier-order-toast" role="status">{notification.text}</p>
            )}
        </section>
    )
}
