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

export const MAX_QUANTITY = 1_000_000
export const MAX_COMMENT_LENGTH = 500

export const CORRECTION_REASONS = {
    RECEPTION: 'Réception',
    LOSS: 'Casse ou perte',
    CORRECTION: 'Correction',
} as const

export interface StockCorrection {
    expectedQuantity: number
    quantity: number
    reason: string
    comment: string
}

// Whole number typed by the operator, null when it is invalid
export function parseQuantity(text: string): number | null {
    const value = /^\d{1,7}$/.test(text.trim()) ? Number(text) : null
    return value !== null && value <= MAX_QUANTITY ? value : null
}

export type Stock = z.infer<typeof stockSchema>
export type StockSort = z.infer<typeof stockSortSchema>
export type StockSearch = z.infer<typeof stockSearchSchema>
