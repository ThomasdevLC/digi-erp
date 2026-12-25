import { queryOptions, useMutation } from '@tanstack/react-query'
import { fetchProfile, login, logout } from '@/api/auth.api'
import { useAuthStore } from '@/store/auth.store'

export const profileQueryOptions = queryOptions({ queryKey: ['profile'], queryFn: fetchProfile })

export function useLogin() {
    return useMutation({
        mutationFn: login,
        onSuccess: ({ token }) => useAuthStore.getState().openSession(token),
    })
}

export function useLogout() {
    return useMutation({
        mutationFn: logout,
        // Even when the API cannot be reached, the browser forgets the token
        onSettled: () => useAuthStore.getState().closeSession(),
    })
}
