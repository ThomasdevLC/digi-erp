import { request } from '@/lib/http-client'
import { inventorySchema, inventorySummarySchema } from '@/schemas/inventory.schema'
import type { InventoryInput } from '@/schemas/inventory.schema'
import { pageSchema } from '@/schemas/reference.schema'

const PAGE_SIZE = 10

export const fetchInventories = (page: number) =>
    request(`/inventaires?page=${page - 1}&size=${PAGE_SIZE}`, pageSchema(inventorySummarySchema))

export const fetchInventory = (id: string) => request(`/inventaires/${id}`, inventorySchema)

export const createInventory = (input: InventoryInput) =>
    request('/inventaires', inventorySchema, { method: 'POST', body: input })
