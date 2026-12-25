import { z } from 'zod'

export const loginSchema = z.object({
    email: z.email('Email invalide'),
    password: z.string().min(1, 'Le mot de passe est requis'),
})

export const sessionSchema = z.object({ token: z.string().min(1) })

export type LoginInput = z.infer<typeof loginSchema>
