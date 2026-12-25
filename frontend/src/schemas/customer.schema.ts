import { z } from 'zod'
import { listSearchFields, text } from './reference.schema'

export const CIVILITIES = { MR: 'M.', MRS: 'Mme' } as const

const civilitySchema = z.enum(['MR', 'MRS'])

export const customerSummarySchema = z.object({
    id: z.number().int(),
    civility: civilitySchema.nullable(),
    lastname: z.string(),
    firstname: z.string(),
    email: z.string().nullable(),
    phone: z.string().nullable(),
})

// As written on a parcel, copied in each order
export const postalAddressSchema = z.object({
    streetNumber: z.string(),
    streetName: z.string(),
    addition1: z.string().nullable(),
    addition2: z.string().nullable(),
    addition3: z.string().nullable(),
    townName: z.string(),
    postalCode: z.string(),
})

export const customerSchema = customerSummarySchema.extend({
    addresses: z.array(
        postalAddressSchema.extend({ id: z.number().int(), townId: z.number().int() }),
    ),
    updatedBy: z.string(),
    updatedAt: z.string(),
})

export const historyEntrySchema = z.object({
    id: z.number().int(),
    action: z.enum(['CREATED', 'UPDATED', 'DELETED']),
    author: z.string(),
    createdAt: z.string(),
    detail: z.string(),
})

export const historySchema = z.array(historyEntrySchema)

export const customerSearchSchema = z.object({
    search: z.string().optional().catch(undefined),
    sort: z.enum(['LASTNAME', 'FIRSTNAME', 'EMAIL']).optional().catch(undefined),
    ...listSearchFields,
})

const optional = (max: number) => z.string().trim().max(max, `${max} caractères maximum`)

export const customerFormSchema = z.object({
    civility: z.union([z.literal(''), civilitySchema]),
    lastname: text(100),
    firstname: text(100),
    email: z.union([z.literal(''), z.email('Email invalide')]),
    phone: z
        .string()
        .trim()
        .regex(/^(\+?[0-9 .()-]{6,19})?$/, 'Téléphone invalide'),
    addresses: z
        .array(
            z.object({
                id: z.number().optional(),
                streetNumber: text(10),
                streetName: text(150),
                addition1: optional(100),
                addition2: optional(100),
                addition3: optional(100),
                town: z
                    .object({ id: z.number(), name: z.string(), postalCode: z.string() })
                    .nullable()
                    .refine((town) => town !== null, 'La commune est requise'),
            }),
        )
        .min(1, 'Au moins une adresse est obligatoire'),
})

export type PostalAddress = z.infer<typeof postalAddressSchema>
export type Customer = z.infer<typeof customerSchema>
export type CustomerSearch = z.infer<typeof customerSearchSchema>
export type CustomerSort = NonNullable<CustomerSearch['sort']>
// The town is only empty while the form is being filled in
export type CustomerFormInput = z.input<typeof customerFormSchema>
export type CustomerForm = z.output<typeof customerFormSchema>
export type History = z.infer<typeof historySchema>
