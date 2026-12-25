import { request } from '@/lib/http-client'
import { messageSchema } from '@/schemas/message.schema'

export type OrderMessageType = 'confirmation' | 'avis-expedition'

export const orderMessagePath = (orderId: number, type: OrderMessageType) =>
    `/commandes/${orderId}/communications/${type}`

export const fetchOrderMessage = (orderId: number, type: OrderMessageType) =>
    request(orderMessagePath(orderId, type), messageSchema)

export const sendOrderMessage = (orderId: number, type: OrderMessageType) =>
    request(`${orderMessagePath(orderId, type)}/envoi`, messageSchema, { method: 'POST' })

export const fetchReplenishment = () => request('/reapprovisionnement', messageSchema)

export const sendReplenishment = (recipient: string) =>
    request('/reapprovisionnement/envoi', messageSchema, { method: 'POST', body: { recipient } })
