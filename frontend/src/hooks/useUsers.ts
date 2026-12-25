import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { createUser, fetchRoles, fetchUsers, updateUser } from '@/api/users.api'
import { profileQueryOptions } from './useAuth'

const USERS_KEY = ['users']

export const useUsers = () => useQuery({ queryKey: USERS_KEY, queryFn: fetchUsers })

export const useRoles = () => useQuery({ queryKey: ['roles'], queryFn: fetchRoles })

export function useCreateUser() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: createUser,
        onSuccess: () => queryClient.invalidateQueries({ queryKey: USERS_KEY }),
    })
}

export function useUpdateUser() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: updateUser,
        onSuccess: () =>
            Promise.all([
                queryClient.invalidateQueries({ queryKey: USERS_KEY }),
                queryClient.invalidateQueries({ queryKey: profileQueryOptions.queryKey }),
            ]),
    })
}
