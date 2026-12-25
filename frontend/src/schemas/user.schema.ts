import { z } from 'zod'

const MAX_PASSWORD_BYTES = 72

export const userSchema = z.object({
    id: z.number().int().positive(),
    // Nullable in the database for old accounts
    firstname: z.string().nullable(),
    lastname: z.string().nullable(),
    email: z.string(),
    active: z.boolean(),
    roles: z.array(z.string()),
})

export const roleSchema = z.object({ id: z.number().int(), roleLabel: z.string() })

const passwordSchema = z
    .string()
    .min(8, 'Le mot de passe doit contenir au moins 8 caractères')
    .regex(
        /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).+$/,
        'Le mot de passe doit contenir une minuscule, une majuscule, un chiffre et un caractère spécial',
    )
    .refine(
        (password) => new TextEncoder().encode(password).length <= MAX_PASSWORD_BYTES,
        'Le mot de passe ne peut pas dépasser 72 octets (un caractère accentué en compte 2 ou plus)',
    )

export const createUserSchema = z.object({
    firstname: z.string().trim().min(1, 'Le prénom est requis').max(100, '100 caractères maximum'),
    lastname: z.string().trim().min(1, 'Le nom est requis').max(100, '100 caractères maximum'),
    email: z.email('Email invalide'),
    password: passwordSchema,
    roles: z.array(z.string()).min(1, 'Au moins un rôle est obligatoire'),
})

// An empty password keeps the current one.
export const updateUserSchema = createUserSchema.extend({
    password: z.union([z.literal(''), passwordSchema]),
})

export type Role = z.infer<typeof roleSchema>
export type User = z.infer<typeof userSchema>

// Known by the code, which gives them their rights: the API neither renames nor deletes them
const SYSTEM_ROLES = new Map([
    ['ADMIN', 'Administrateur'],
    ['OP_COLIS', 'Opérateur colis'],
    ['OP_STOCK', 'Opérateur stock'],
])

export const isSystemRole = (role: string) => SYSTEM_ROLES.has(role)

export const roleName = (role: string) => SYSTEM_ROLES.get(role) ?? role

export const roleInputSchema = z.object({
    roleLabel: z.string().trim().min(1, 'Le libellé est requis').max(100, '100 caractères maximum'),
})

export const fullName = ({ firstname, lastname, email }: User) =>
    [firstname, lastname].filter(Boolean).join(' ') || email

export type UserFormInput = z.infer<typeof createUserSchema>
export type UserChanges = Partial<UserFormInput> & { active?: boolean }
