import { createRoute } from '@tanstack/react-router'
import { MonthlyOrders } from '@/components/MonthlyOrders'
import { OngoingOrdersCard, ShippedParcelsCard, TodayOrdersCard } from '@/components/OrderCards'
import { OrderStatuses } from '@/components/OrderStatuses'
import { RecentOrders } from '@/components/RecentOrders'
import { StockAlertsCard, StockAlertsList } from '@/components/StockAlerts'
import styles from '@/components/Dashboard.module.css'
import { canOpen } from '@/lib/access'
import { toParisDay } from '@/lib/format'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/',
    component: DashboardPage,
})

// Each block follows the rights of the page its figures come from
function DashboardPage() {
    const { user } = Route.useRouteContext()
    const today = toParisDay(new Date())
    const seesOrders = canOpen(user, '/commandes')
    const seesParcels = canOpen(user, '/statistiques')
    const seesStockAlerts = canOpen(user, '/reapprovisionnement')

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Tableau de bord</h1>
                    <p>Vue d’ensemble de l’activité</p>
                </div>
            </div>
            <div className="card-grid">
                {seesParcels && <TodayOrdersCard today={today} />}
                {seesOrders && (
                    <OngoingOrdersCard today={today} withDelay={canOpen(user, '/indicateurs')} />
                )}
                {seesParcels && <ShippedParcelsCard today={today} />}
                {seesStockAlerts && <StockAlertsCard />}
            </div>
            {seesParcels && <MonthlyOrders today={today} />}
            {seesOrders && (
                <div className={styles.columns}>
                    <RecentOrders />
                    <OrderStatuses />
                </div>
            )}
            {seesStockAlerts && !seesOrders && <StockAlertsList />}
        </>
    )
}
