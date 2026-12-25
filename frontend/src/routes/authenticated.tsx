import { createRoute, redirect } from '@tanstack/react-router'
import { Layout } from '@/components/Layout'
import { profileQueryOptions } from '@/hooks/useAuth'
import { ApiError } from '@/lib/http-client'
import { useAuthStore } from '@/store/auth.store'
import { Route as rootRoute } from './__root'

/** Parent of every page needing a session, gives them the current user. */
export const Route = createRoute({
    getParentRoute: () => rootRoute,
    id: 'authenticated',
    beforeLoad: async ({ context: { queryClient }, location }) => {
        const toLogin = redirect({ to: '/connexion', search: { redirect: location.href } })
        if (!useAuthStore.getState().token) throw toLogin

        try {
            return { user: await queryClient.ensureQueryData(profileQueryOptions) }
        } catch (error) {
            throw error instanceof ApiError && error.status === 401 ? toLogin : error
        }
    },
    component: Layout,
})
