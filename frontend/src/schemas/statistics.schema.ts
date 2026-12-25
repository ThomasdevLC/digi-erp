import { z } from 'zod'
import { startOfMonth } from '@/lib/dates'
import { toParisDay } from '@/lib/format'

const integer = z.number().int()

export const activitySchema = z.object({
    createdOrders: integer,
    shippedOrders: integer,
    averageDelaySeconds: integer.nullable(),
    shippedPoints: integer,
    shippedValueCents: integer,
    shippingCents: integer,
    topItems: z.array(z.object({ itemId: integer, itemName: z.string(), quantity: integer })),
})

export const currentStateSchema = z.object({
    pendingOrders: integer,
    ongoingOrders: integer,
    outOfStockItems: z.array(z.string()),
})

export const parcelStatisticsSchema = z.object({
    months: z.array(
        z.object({ month: z.string(), createdOrders: integer, shippedOrders: integer }),
    ),
    // Without name for the parcels shipped before packagings were saved
    packagings: z.array(z.object({ packagingName: z.string().nullable(), parcels: integer })),
    totalWeightGrams: integer,
    shippingCents: integer,
})

// Period kept in the address of the page. The API checks it and explains what is wrong.
export const periodSearchSchema = z.object({
    start: z.string().optional().catch(undefined),
    end: z.string().optional().catch(undefined),
})

export interface Period {
    start: string
    end: string
}

// Current month by default
export function toPeriod(search: Partial<Period>): Period {
    const today = toParisDay(new Date())
    const { start = startOfMonth(today), end = today } = search
    return { start, end }
}

export type ParcelStatistics = z.infer<typeof parcelStatisticsSchema>
