import { request, send } from '@/lib/http-client'
import { sessionSchema } from '@/schemas/auth.schema'
import type { LoginInput } from '@/schemas/auth.schema'
import { userSchema } from '@/schemas/user.schema'

export const login = (input: LoginInput) =>
    request('/auth/login', sessionSchema, {
        method: 'POST',
        body: input,
        ignoreUnauthorized: true,
    })

export const logout = () => send('/auth/logout', { method: 'POST', ignoreUnauthorized: true })

export const fetchProfile = () => request('/auth/me', userSchema)
