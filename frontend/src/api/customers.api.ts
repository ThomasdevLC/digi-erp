import { request, send } from '@/lib/http-client'
import { customerSchema, customerSummarySchema, historySchema } from '@/schemas/customer.schema'
import type { CustomerForm, CustomerSearch } from '@/schemas/customer.schema'
import { fetchPage } from './pages'

export const fetchCustomers = (search: CustomerSearch) =>
    fetchPage('/clients', customerSummarySchema, search)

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
