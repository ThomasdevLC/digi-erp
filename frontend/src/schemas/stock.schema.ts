import { z } from 'zod'

export const stockSchema = z.object({
    id: z.number().int(),
    itemId: z.number().int(),
    itemName: z.string(),
    quantity: z.number().int(),
    points: z.number().int(),
    valueCents: z.number().int(),
    weightGrams: z.number().int(),
    lengthMm: z.number().int(),
    widthMm: z.number().int(),
    heightMm: z.number().int(),
    volumeMm3: z.number().int(),
})

export const stockPageSchema = z.object({
    content: z.array(stockSchema),
    totalElements: z.number().int(),
    totalPages: z.number().int(),
})

export const stockSortSchema = z.enum(['NAME', 'QUANTITY', 'POINTS', 'WEIGHT'])

// Search kept in the address of the page, invalid values fall back to the defaults.
export const stockSearchSchema = z.object({
    name: z.string().optional().catch(undefined),
    sort: stockSortSchema.optional().catch(undefined),
    direction: z.enum(['ASC', 'DESC']).optional().catch(undefined),
    page: z.number().int().min(1).optional().catch(undefined),
})

export type StockSort = z.infer<typeof stockSortSchema>
export type StockSearch = z.infer<typeof stockSearchSchema>
