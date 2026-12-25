import { request, send } from '@/lib/http-client'
import { customerPageSchema, customerSchema, historySchema } from '@/schemas/customer.schema'
import type { CustomerForm, CustomerSearch } from '@/schemas/customer.schema'

const PAGE_SIZE = 10

export function fetchCustomers({ search, sort, direction, page = 1 }: CustomerSearch) {
    const params = new URLSearchParams({ page: String(page - 1), size: String(PAGE_SIZE) })
    if (search) params.set('search', search)
    if (sort) params.set('sort', sort)
    if (direction) params.set('direction', direction)
    return request(`/clients?${params}`, customerPageSchema)
}

export const fetchCustomer = (id: string) => request(`/clients/${id}`, customerSchema)

export const fetchCustomerHistory = (id: string) =>
    request(`/clients/${id}/historique`, historySchema)

export function saveCustomer(id: number | undefined, form: CustomerForm) {
    const body = {
        ...form,
        civility: form.civility || null,
        addresses: form.addresses.map(({ town, ...address }) => ({ ...address, townId: town.id })),
    }
    return id === undefined
        ? request('/clients', customerSchema, { method: 'POST', body })
        : request(`/clients/${id}`, customerSchema, { method: 'PUT', body })
}

export const deleteCustomer = (id: number) => send(`/clients/${id}`, { method: 'DELETE' })
