import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
    deleteCustomer,
    fetchCustomer,
    fetchCustomerHistory,
    fetchCustomers,
    saveCustomer,
} from '@/api/customers.api'
import type { CustomerForm, CustomerSearch } from '@/schemas/customer.schema'

const LIST_KEY = ['customers', 'list']
const customerKey = (id: string) => ['customers', 'detail', id]

export const useCustomers = (search: CustomerSearch) =>
    useQuery({
        queryKey: [...LIST_KEY, search],
        queryFn: () => fetchCustomers(search),
        placeholderData: keepPreviousData,
    })

export const useCustomer = (id: string) =>
    useQuery({ queryKey: customerKey(id), queryFn: () => fetchCustomer(id) })

export const useCustomerHistory = (id: string) =>
    useQuery({
        queryKey: [...customerKey(id), 'history'],
        queryFn: () => fetchCustomerHistory(id),
    })

export function useSaveCustomer(id?: number) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (form: CustomerForm) => saveCustomer(id, form),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: ['customers'] }),
    })
}

export function useDeleteCustomer() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: deleteCustomer,
        onSuccess: () => queryClient.invalidateQueries({ queryKey: LIST_KEY }),
    })
}
