import { z } from 'zod'

const integer = z.number().int()

const summary = {
    id: integer,
    createdAt: z.string(),
    author: z.string(),
    comment: z.string().nullable(),
}

export const inventorySummarySchema = z.object({
    ...summary,
    itemCount: integer,
    gapCount: integer,
})

export const inventorySchema = z.object({
    ...summary,
    lines: z.array(
        z.object({
            // Empty once the item is deleted
            itemId: integer.nullable(),
            itemName: z.string(),
            expectedQuantity: integer,
            countedQuantity: integer,
            gap: integer,
        }),
    ),
})

export const inventorySearchSchema = z.object({
    page: integer.min(1).optional().catch(undefined),
})

export interface InventoryInput {
    comment: string
    lines: { itemId: number; expectedQuantity: number; countedQuantity: number }[]
}
