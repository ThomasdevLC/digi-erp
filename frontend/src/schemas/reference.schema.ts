import { z } from 'zod'
import { eurosToCents } from '@/lib/format'

const trace = { updatedBy: z.string(), updatedAt: z.string() }
const integer = z.number().int()

// Search kept in the address of the page, invalid values fall back to the defaults
export const listSearchFields = {
    direction: z.enum(['ASC', 'DESC']).optional().catch(undefined),
    page: integer.min(1).optional().catch(undefined),
}

export const pageSchema = <T extends z.ZodType>(content: T) =>
    z.object({
        content: z.array(content),
        totalElements: integer,
        totalPages: integer,
    })

export interface PageOf<T> {
    content: T[]
    totalElements: number
    totalPages: number
}

const dimensions = { lengthMm: integer, widthMm: integer, heightMm: integer, volumeMm3: integer }

export const itemSchema = z.object({
    id: integer,
    name: z.string(),
    weightGrams: integer,
    ...dimensions,
    points: integer,
    valueCents: integer,
    ...trace,
})

export const packagingSchema = z.object({
    id: integer,
    name: z.string(),
    ...dimensions,
    weightGrams: integer,
    ...trace,
})

export const townSchema = z.object({
    id: integer,
    name: z.string(),
    postalCode: z.string(),
    ...trace,
})

export const shippingFeeSchema = z.object({
    id: integer,
    label: z.string(),
    maxWeightGrams: integer,
    priceCents: integer,
    ...trace,
})

export const settingSchema = z.object({
    code: z.string(),
    label: z.string(),
    value: integer,
    min: integer,
    max: integer,
    ...trace,
})

// Forms hold text, their schemas turn it into the numbers expected by the API
export const text = (max: number) =>
    z.string().trim().min(1, 'Ce champ est requis').max(max, `${max} caractères maximum`)

export const wholeNumber = (min: number, max: number) =>
    z
        .string()
        .trim()
        .regex(/^\d+$/, 'Entrez un nombre entier')
        .transform(Number)
        .refine((value) => value >= min && value <= max, `Entre ${min} et ${max}`)

const euros = z.string().transform((value, context) => {
    const cents = eurosToCents(value)
    if (cents !== null) return cents
    context.addIssue({ code: 'custom', message: 'Entrez un montant en euros, par exemple 12,90' })
    return z.NEVER
})

const dimension = wholeNumber(1, 100_000)
const weight = wholeNumber(1, 10_000_000)

export const packagingInputSchema = z.object({
    name: text(150),
    lengthMm: dimension,
    widthMm: dimension,
    heightMm: dimension,
    weightGrams: weight,
})

export const itemInputSchema = packagingInputSchema.extend({
    points: wholeNumber(0, 1_000_000),
    valueCents: euros,
})

export const townInputSchema = z.object({
    name: text(100),
    postalCode: z
        .string()
        .trim()
        .regex(/^\d{5}$/, 'Le code postal doit contenir 5 chiffres'),
})

export const shippingFeeInputSchema = z.object({
    label: text(100),
    maxWeightGrams: weight,
    priceCents: euros,
})

export type Town = z.infer<typeof townSchema>
export type Setting = z.infer<typeof settingSchema>
