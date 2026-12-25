import { z } from 'zod'
import { postalAddressSchema } from './customer.schema'
import { listSearchFields, wholeNumber } from './reference.schema'

export const ORDER_STATUSES = {
    PENDING: 'En attente',
    ONGOING: 'En préparation',
    DONE: 'Expédiée',
} as const

const integer = z.number().int()
const statusSchema = z.enum(['PENDING', 'ONGOING', 'DONE'])

export const orderSummarySchema = z.object({
    id: integer,
    customerId: integer,
    customerLastname: z.string(),
    customerFirstname: z.string(),
    status: statusSchema,
    totalPoints: integer,
    totalValueCents: integer,
    trackingNumber: z.string().nullable(),
    createdAt: z.string(),
    shippedAt: z.string().nullable(),
})

export const orderSchema = orderSummarySchema.extend({
    comment: z.string().nullable(),
    deliveryAddress: postalAddressSchema,
    lines: z.array(
        z.object({
            itemId: integer,
            itemName: z.string(),
            quantity: integer,
            points: integer,
            valueCents: integer,
            totalPoints: integer,
            totalValueCents: integer,
            availableQuantity: integer,
        }),
    ),
    // Empty until the packaging is validated
    parcel: z
        .object({
            packagingName: z.string(),
            packagingLengthMm: integer,
            packagingWidthMm: integer,
            packagingHeightMm: integer,
            packagingWeightGrams: integer,
            itemsVolumeMm3: integer,
            fillRatePercent: integer,
            totalWeightGrams: integer,
            shippingFeeLabel: z.string(),
            shippingCents: integer,
        })
        .nullable(),
    processedAt: z.string().nullable(),
    updatedBy: z.string(),
    updatedAt: z.string(),
})

export const packagingProposalSchema = z.object({
    itemsVolumeMm3: integer,
    itemsWeightGrams: integer,
    fillRatePercent: integer,
    recommendedPackagingId: integer.nullable(),
    packagings: z.array(
        z.object({
            packagingId: integer,
            name: z.string(),
            lengthMm: integer,
            widthMm: integer,
            heightMm: integer,
            fillPercent: integer,
            totalWeightGrams: integer,
            shippingCents: integer.nullable(),
            unavailableReason: z.string().nullable(),
        }),
    ),
    rejectedPackagings: z.array(
        z.object({ packagingId: integer, name: z.string(), reason: z.string() }),
    ),
})

export const orderSearchSchema = z.object({
    // A number typed alone is read as such in the address
    search: z.coerce.string().optional().catch(undefined),
    status: statusSchema.optional().catch(undefined),
    sort: z.enum(['NUMBER', 'CUSTOMER']).optional().catch(undefined),
    ...listSearchFields,
})

export const orderFormSchema = z.object({
    // Empty when the address already copied in the order is kept
    addressId: z.string(),
    comment: z.string().trim().max(500, '500 caractères maximum'),
    lines: z
        .array(
            z.object({
                itemId: z.number(),
                itemName: z.string(),
                points: z.number(),
                valueCents: z.number(),
                availableQuantity: z.number(),
                quantity: wholeNumber(1, 100_000),
            }),
        )
        .min(1, 'Ajoutez au moins un article'),
})

export const newOrderFormSchema = orderFormSchema.extend({
    addressId: z.string().min(1, 'Choisissez une adresse'),
})

export const MAX_TRACKING_NUMBER_LENGTH = 50

export type PackagingProposal = z.infer<typeof packagingProposalSchema>
export type Order = z.infer<typeof orderSchema>
export type OrderSearch = z.infer<typeof orderSearchSchema>
export type OrderStatus = z.infer<typeof statusSchema>
export type OrderSort = NonNullable<OrderSearch['sort']>
export type OrderFormInput = z.input<typeof orderFormSchema>
export type OrderFormOutput = z.output<typeof orderFormSchema>
