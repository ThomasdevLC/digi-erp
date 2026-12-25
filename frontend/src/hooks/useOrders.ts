import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
    calculatePackaging,
    createOrder,
    fetchOrder,
    fetchOrderHistory,
    fetchOrders,
    saveTrackingNumber,
    shipOrder,
    updateOrder,
    validatePackaging,
} from '@/api/orders.api'
import type { OrderFilter } from '@/api/orders.api'
import type { Order, OrderFormOutput } from '@/schemas/order.schema'

const ORDERS_KEY = ['orders']

// Several operators follow the same orders: each page opened asks for the current state
export const useOrders = (filter: OrderFilter) =>
    useQuery({
        queryKey: [...ORDERS_KEY, 'list', filter],
        queryFn: () => fetchOrders(filter),
        placeholderData: keepPreviousData,
        staleTime: 0,
    })

export const useOrder = (id: string) =>
    useQuery({
        queryKey: [...ORDERS_KEY, 'detail', id],
        queryFn: () => fetchOrder(id),
        staleTime: 0,
    })

export const useOrderHistory = (id: string) =>
    useQuery({
        queryKey: [...ORDERS_KEY, 'detail', id, 'history'],
        queryFn: () => fetchOrderHistory(id),
        staleTime: 0,
    })

// Refreshed after a refusal too: somebody else may have changed the order
function useOrderMutation<V>(mutationFn: (variables: V) => Promise<Order>) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn,
        onSettled: () => queryClient.invalidateQueries({ queryKey: ORDERS_KEY }),
    })
}

export const useSaveOrder = (target: { customerId: number } | { orderId: number }) =>
    useOrderMutation((form: OrderFormOutput) =>
        'orderId' in target
            ? updateOrder(target.orderId, form)
            : createOrder(target.customerId, form),
    )

// Calculated on demand and never kept: the reference data may change at any time
export const useCalculatePackaging = (id: number) =>
    useMutation({ mutationFn: () => calculatePackaging(id) })

export const useValidatePackaging = (id: number) =>
    useOrderMutation((packagingId: number) => validatePackaging(id, packagingId))

export const useShipOrder = (id: number) =>
    useOrderMutation((trackingNumber: string) => shipOrder(id, trackingNumber))

export const useSaveTrackingNumber = (id: number) =>
    useOrderMutation((trackingNumber: string) => saveTrackingNumber(id, trackingNumber))
