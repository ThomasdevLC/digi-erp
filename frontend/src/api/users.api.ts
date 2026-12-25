import { z } from 'zod'
import { request } from '@/lib/http-client'
import { roleSchema, userSchema } from '@/schemas/user.schema'
import type { UserChanges, UserFormInput } from '@/schemas/user.schema'

export const fetchUsers = () => request('/utilisateurs', z.array(userSchema))

export const fetchRoles = () => request('/roles', z.array(roleSchema))

export const saveRole = (id: number | undefined, input: unknown) =>
    id === undefined
        ? request('/roles', roleSchema, { method: 'POST', body: input })
        : request(`/roles/${id}`, roleSchema, { method: 'PATCH', body: input })

export const createUser = (input: UserFormInput) =>
    request('/utilisateurs', userSchema, { method: 'POST', body: input })

export const updateUser = ({ id, changes }: { id: number; changes: UserChanges }) =>
    request(`/utilisateurs/${id}`, userSchema, { method: 'PATCH', body: changes })
