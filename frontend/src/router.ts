import type { QueryClient } from '@tanstack/react-query'
import { createRouter } from '@tanstack/react-router'
import type { RouterHistory } from '@tanstack/react-router'
import { useAuthStore } from '@/store/auth.store'
import { Route as rootRoute } from './routes/__root'
import { Route as authenticatedRoute } from './routes/authenticated'
import { Route as businessSettingsRoute } from './routes/business-settings'
import { Route as catalogueRoute } from './routes/catalogue'
import { Route as customerRoute } from './routes/customer'
import { Route as customersRoute } from './routes/customers'
import { Route as forbiddenRoute } from './routes/forbidden'
import { Route as indexRoute } from './routes/index'
import { Route as loginRoute } from './routes/login'
import { Route as newOrderRoute } from './routes/new-order'
import { Route as orderRoute } from './routes/order'
import { Route as ordersRoute } from './routes/orders'
import { Route as inventoriesRoute } from './routes/inventories'
import { Route as inventoryRoute } from './routes/inventory'
import { Route as newInventoryRoute } from './routes/new-inventory'
import { Route as packagingsRoute } from './routes/packagings'
import { Route as parcelStatisticsRoute } from './routes/parcel-statistics'
import { Route as replenishmentRoute } from './routes/replenishment'
import { Route as rolesRoute } from './routes/roles'
import { Route as statisticsRoute } from './routes/statistics'
import { Route as stockRoute } from './routes/stock'
import { Route as stocksRoute } from './routes/stocks'
import { Route as usersRoute } from './routes/users'

const routeTree = rootRoute.addChildren([
    loginRoute,
    authenticatedRoute.addChildren([
        indexRoute,
        usersRoute,
        customersRoute,
        customerRoute,
        ordersRoute,
        newOrderRoute,
        orderRoute,
        inventoriesRoute,
        inventoryRoute,
        newInventoryRoute,
        parcelStatisticsRoute,
        replenishmentRoute,
        statisticsRoute,
        stockRoute,
        stocksRoute,
        rolesRoute,
        catalogueRoute,
        packagingsRoute,
        businessSettingsRoute,
        forbiddenRoute,
    ]),
])

export const createAppRouter = (queryClient: QueryClient, history?: RouterHistory) =>
    createRouter({ routeTree, history, context: { queryClient } })

export type AppRouter = ReturnType<typeof createAppRouter>

// Goes back to the login page, without any data left, as soon as the session ends.
export const watchSession = (router: AppRouter, queryClient: QueryClient) =>
    useAuthStore.subscribe((state, previous) => {
        if (!previous.token || state.token) return

        queryClient.clear()
        const { href } = router.state.location
        void router.navigate({
            to: '/connexion',
            search: state.sessionExpired ? { redirect: href } : {},
        })
    })

declare module '@tanstack/react-router' {
    interface Register {
        router: AppRouter
    }
}
