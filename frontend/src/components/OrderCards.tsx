import { useOrders } from '@/hooks/useOrders'
import { useActivity, useParcelStatistics } from '@/hooks/useStatistics'
import { addDays, startOfMonth, startOfPreviousMonth } from '@/lib/dates'
import { formatDuration, formatNumber } from '@/lib/format'
import { StatCard, Trend } from './StatCard'

interface CardProps {
    today: string
}

export function TodayOrdersCard({ today }: CardProps) {
    const yesterday = addDays(today, -1)
    const current = useParcelStatistics({ start: today, end: today })
    const previous = useParcelStatistics({ start: yesterday, end: yesterday })
    const created = current.data?.months[0].createdOrders
    const createdYesterday = previous.data?.months[0].createdOrders

    return (
        <StatCard
            icon="order"
            label="Commandes du jour"
            value={created === undefined ? undefined : formatNumber(created)}
            hint={
                created !== undefined &&
                createdYesterday !== undefined && (
                    <Trend
                        gap={created - createdYesterday}
                        since="depuis hier"
                        same="Autant qu’hier"
                    />
                )
            }
            query={{
                error: current.error ?? previous.error,
                refetch: () => Promise.all([current.refetch(), previous.refetch()]),
            }}
        />
    )
}

export function ShippedParcelsCard({ today }: CardProps) {
    const query = useParcelStatistics({
        start: startOfPreviousMonth(today),
        end: today,
    })
    const [previous, current] = query.data?.months ?? []

    return (
        <StatCard
            icon="truck"
            label="Colis expédiés ce mois-ci"
            value={current && formatNumber(current.shippedOrders)}
            hint={previous && `Mois précédent : ${formatNumber(previous.shippedOrders)}`}
            query={query}
        />
    )
}

export function OngoingOrdersCard({ today, withDelay }: CardProps & { withDelay: boolean }) {
    const query = useOrders({ status: 'ONGOING' })

    return (
        <StatCard
            icon="bell"
            label="En préparation"
            value={query.data && formatNumber(query.data.totalElements)}
            hint={withDelay ? <AverageDelay today={today} /> : 'Commandes à expédier'}
            query={query}
        />
    )
}

function AverageDelay({ today }: CardProps) {
    const { data, isError } = useActivity({ start: startOfMonth(today), end: today })

    if (isError) return 'Délai moyen indisponible'
    if (!data) return 'Calcul du délai moyen…'
    if (data.averageDelaySeconds === null) return 'Aucune expédition ce mois-ci'
    return `Délai moyen de la création à l’expédition ce mois-ci : ${formatDuration(data.averageDelaySeconds)}`
}
