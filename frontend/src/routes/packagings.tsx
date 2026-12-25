import { createRoute, Link } from '@tanstack/react-router'
import { PackagingsSection } from '@/components/references'
import { StatCard } from '@/components/StatCard'
import { useReferences, useSettings } from '@/hooks/useReference'
import { useParcelStatistics } from '@/hooks/useStatistics'
import { checkAccess } from '@/lib/access'
import { lastTwelveMonths, startOfWeek } from '@/lib/dates'
import { formatDay, formatNumber, toParisDay } from '@/lib/format'
import { packagingSchema } from '@/schemas/reference.schema'
import type { ParcelStatistics, Period } from '@/schemas/statistics.schema'
import { Route as authenticatedRoute } from './authenticated'

const FILL_RATE = 'PACKAGING_FILL_RATE'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/conditionnement',
    beforeLoad: ({ context }) => checkAccess(context.user, '/conditionnement'),
    component: PackagingsPage,
})

function PackagingsPage() {
    const today = toParisDay(new Date())
    const year = lastTwelveMonths(today)

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Gestion des conditionnements</h1>
                    <p>Gérez les emballages de vos colis</p>
                </div>
            </div>
            <div className="card-grid">
                <TotalCard />
                <MostUsedCard period={year} />
                <WeekCard period={{ start: startOfWeek(today), end: today }} />
                <FillRateCard />
            </div>
            <PackagingsSection period={year} />
        </>
    )
}

function TotalCard() {
    const { data, error, refetch } = useReferences('/emballages', packagingSchema, {
        search: '',
        page: 1,
    })

    return (
        <StatCard
            icon="packaging"
            label="Total emballages"
            value={data && formatNumber(data.totalElements)}
            hint="Au total"
            error={error}
            onRetry={() => void refetch()}
        />
    )
}

function mostUsed({ packagings }: ParcelStatistics) {
    const named = packagings.filter(({ packagingName }) => packagingName !== null)
    if (named.length === 0) return { value: 'Aucun', hint: 'Aucun colis expédié en 12 mois' }

    const max = Math.max(...named.map(({ parcels }) => parcels))
    const [first, ...others] = named.filter(({ parcels }) => parcels === max)
    const tie = others.length > 0 ? `, à égalité avec ${others.length} autre(s)` : ''
    return { value: first.packagingName!, hint: `${formatNumber(max)} colis en 12 mois${tie}` }
}

function MostUsedCard({ period }: { period: Period }) {
    const { data, error, refetch } = useParcelStatistics(period)

    return (
        <StatCard
            icon="up"
            label="Le plus utilisé"
            {...(data && mostUsed(data))}
            error={error}
            onRetry={() => void refetch()}
        />
    )
}

function WeekCard({ period }: { period: Period }) {
    const { data, error, refetch } = useParcelStatistics(period)
    // A week may cover two months
    const shipped = data?.months.reduce((sum, { shippedOrders }) => sum + shippedOrders, 0)

    return (
        <StatCard
            icon="truck"
            label="Colis cette semaine"
            value={shipped === undefined ? undefined : formatNumber(shipped)}
            hint={`Expédiés depuis le lundi ${formatDay(period.start)}`}
            error={error}
            onRetry={() => void refetch()}
        />
    )
}

function FillRateCard() {
    const { data, error, refetch } = useSettings()
    const rate = data?.find(({ code }) => code === FILL_RATE)

    return (
        <StatCard
            icon="fill"
            label="Remplissage maximum"
            value={data && (rate ? `${rate.value} %` : 'Non défini')}
            hint={
                <Link to="/parametres-metier" search={{ section: 'parametres' }}>
                    Modifier le taux
                </Link>
            }
            error={error}
            onRetry={() => void refetch()}
        />
    )
}
