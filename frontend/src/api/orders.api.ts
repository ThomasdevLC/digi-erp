import { request } from '@/lib/http-client'
import { historySchema } from '@/schemas/customer.schema'
import { orderSchema, orderSummarySchema, packagingProposalSchema } from '@/schemas/order.schema'
import type { OrderFormOutput, OrderSearch } from '@/schemas/order.schema'
import { fetchPage } from './pages'

export type OrderFilter = OrderSearch & { customerId?: number }

export const fetchOrders = (filter: OrderFilter) =>
    fetchPage('/commandes', orderSummarySchema, filter)

export const fetchOrder = (id: string) => request(`/commandes/${id}`, orderSchema)

export const fetchOrderHistory = (id: string) =>
    request(`/commandes/${id}/historique`, historySchema)

const toBody = ({ addressId, comment, lines }: OrderFormOutput) => ({
    addressId: addressId ? Number(addressId) : null,
    comment,
    lines: lines.map(({ itemId, quantity }) => ({ itemId, quantity })),
})

export const createOrder = (customerId: number, form: OrderFormOutput) =>
    request('/commandes', orderSchema, { method: 'POST', body: { customerId, ...toBody(form) } })

export const updateOrder = (id: number, form: OrderFormOutput) =>
    request(`/commandes/${id}`, orderSchema, { method: 'PUT', body: toBody(form) })

export const calculatePackaging = (id: number) =>
    request(`/commandes/${id}/conditionnement`, packagingProposalSchema)

export const validatePackaging = (id: number, packagingId: number) =>
    request(`/commandes/${id}/conditionnement`, orderSchema, {
        method: 'POST',
        body: { packagingId },
    })

export const shipOrder = (id: number, trackingNumber: string) =>
    request(`/commandes/${id}/expedition`, orderSchema, {
        method: 'POST',
        body: { trackingNumber },
    })

export const saveTrackingNumber = (id: number, trackingNumber: string) =>
    request(`/commandes/${id}/suivi`, orderSchema, { method: 'PUT', body: { trackingNumber } })
