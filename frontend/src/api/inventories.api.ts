import { request } from '@/lib/http-client'
import { inventorySchema, inventorySummarySchema } from '@/schemas/inventory.schema'
import type { InventoryInput } from '@/schemas/inventory.schema'
import { fetchPage } from './pages'

export const fetchInventories = (page: number) =>
    fetchPage('/inventaires', inventorySummarySchema, { page })

export const fetchInventory = (id: string) => request(`/inventaires/${id}`, inventorySchema)

export const createInventory = (input: InventoryInput) =>
    request('/inventaires', inventorySchema, { method: 'POST', body: input })
