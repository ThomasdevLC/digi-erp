import { createRoute } from '@tanstack/react-router'
import { PeriodForm } from '@/components/PeriodForm'
import { useParcelStatistics } from '@/hooks/useStatistics'
import { checkAccess } from '@/lib/access'
import { formatEuros, formatMonth, formatNumber } from '@/lib/format'
import { periodSearchSchema, toPeriod } from '@/schemas/statistics.schema'
import type { Period } from '@/schemas/statistics.schema'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/statistiques',
    validateSearch: periodSearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/statistiques'),
    component: ParcelStatisticsPage,
})

function ParcelStatisticsPage() {
    const { start, end } = toPeriod(Route.useSearch())

    return (
        <>
            <h1>Statistiques des colis</h1>
            <Parcels key={`${start} ${end}`} period={{ start, end }} />
        </>
    )
}

function Parcels({ period }: { period: Period }) {
    const navigate = Route.useNavigate()
    const { data, isPending, isError, error, refetch } = useParcelStatistics(period)

    return (
        <>
            <PeriodForm
                period={period}
                error={error}
                onShow={(search) => void navigate({ search })}
                onRetry={() => void refetch()}
            />
            {isPending && <p role="status">Chargement…</p>}
            {data && !isError && (
                <>
                    <Table>
                        <caption>Activité par mois</caption>
                        <thead>
                            <tr>
                                <th scope="col">Mois</th>
                                <th scope="col">Commandes créées</th>
                                <th scope="col">Colis expédiés</th>
                            </tr>
                        </thead>
                        <tbody>
                            {data.months.map(({ month, createdOrders, shippedOrders }) => (
                                <tr key={month}>
                                    <td>{formatMonth(month)}</td>
                                    <td>{formatNumber(createdOrders)}</td>
                                    <td>{formatNumber(shippedOrders)}</td>
                                </tr>
                            ))}
                        </tbody>
                    </Table>
                    <dl>
                        <dt>Poids total des colis expédiés</dt>
                        <dd>{formatNumber(data.totalWeightGrams)} g</dd>
                        <dt>Frais d’envoi</dt>
                        <dd>{formatEuros(data.shippingCents)}</dd>
                    </dl>
                    {data.packagings.length === 0 ? (
                        <p>Aucun colis expédié sur cette période.</p>
                    ) : (
                        <Table>
                            <caption>Colis par emballage</caption>
                            <thead>
                                <tr>
                                    <th scope="col">Emballage</th>
                                    <th scope="col">Colis</th>
                                </tr>
                            </thead>
                            <tbody>
                                {data.packagings.map(({ packagingName, parcels }) => (
                                    <tr key={packagingName}>
                                        <td>{packagingName ?? 'Non enregistré'}</td>
                                        <td>{formatNumber(parcels)}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </Table>
                    )}
                </>
            )}
        </>
    )
}
