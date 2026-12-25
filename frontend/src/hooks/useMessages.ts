import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
    fetchOrderMessage,
    fetchReplenishment,
    sendOrderMessage,
    sendReplenishment,
} from '@/api/messages.api'
import type { OrderMessageType } from '@/api/messages.api'

// Under the key of the order: a change of the order refreshes its messages
export const useOrderMessage = (orderId: number, type: OrderMessageType) =>
    useQuery({
        queryKey: ['orders', 'detail', String(orderId), 'message', type],
        queryFn: () => fetchOrderMessage(orderId, type),
        staleTime: 0,
    })

// A failure is recorded in the history of the order too
export function useSendOrderMessage(orderId: number, type: OrderMessageType) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: () => sendOrderMessage(orderId, type),
        onSettled: () => queryClient.invalidateQueries({ queryKey: ['orders'] }),
    })
}

export const useReplenishment = () =>
    useQuery({ queryKey: ['replenishment'], queryFn: fetchReplenishment, staleTime: 0 })

export const useSendReplenishment = () => useMutation({ mutationFn: sendReplenishment })
