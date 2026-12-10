export type OrderStatus = 'NEW' | 'APPROVED' | 'REJECTED'

export type OrderReceipt = {
    id: number
    totalPrice: number
    status: OrderStatus
}

export const orderStatusLabel: Record<OrderStatus, string> = {
    NEW: 'Laukia patvirtinimo',
    APPROVED: 'Priimtas',
    REJECTED: 'Atmestas',
}

