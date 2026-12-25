import { z } from 'zod'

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

// Period kept in the address of the page. The API checks it and explains what is wrong.
export const periodSearchSchema = z.object({
    start: z.string().optional().catch(undefined),
    end: z.string().optional().catch(undefined),
})

export interface Period {
    start: string
    end: string
}
