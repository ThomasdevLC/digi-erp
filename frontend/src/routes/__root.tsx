import { createRootRouteWithContext, Outlet } from '@tanstack/react-router'
import type { QueryClient } from '@tanstack/react-query'
import { ErrorAlert } from '@/components/ErrorAlert'

interface RouterContext {
    queryClient: QueryClient
}

export const Route = createRootRouteWithContext<RouterContext>()({
    component: () => <Outlet />,
    errorComponent: ({ error }) => (
        <ErrorAlert error={error} onRetry={() => window.location.reload()} />
    ),
    notFoundComponent: () => <h1>Page introuvable</h1>,
})
