import { Link } from '@tanstack/react-router'
import { useReplenishment } from '@/hooks/useMessages'
import { formatNumber } from '@/lib/format'
import { ApiError } from '@/lib/http-client'
import { parseReplenishment } from '@/lib/replenishment'
import { ErrorAlert } from './ErrorAlert'
import { Panel } from './Panel'
import { StatCard } from './StatCard'

const NOTHING_TO_REPLENISH = 422

function useStockAlerts() {
    const { data, error, refetch } = useReplenishment()
    if (error instanceof ApiError && error.status === NOTHING_TO_REPLENISH) {
        return { groups: [], error: null, refetch }
    }
    return { groups: data && parseReplenishment(data.body), error, refetch }
}

export function StockAlertsCard() {
    const { groups, error, refetch } = useStockAlerts()

    return (
        <StatCard
            icon="siren"
            label="Alertes stock"
            value={groups && formatNumber(groups.flatMap(({ items }) => items).length)}
            hint="Articles en rupture ou sous le seuil d’alerte"
            query={{ error, refetch }}
        />
    )
}

export function StockAlertsList() {
    const { groups, error, refetch } = useStockAlerts()

    return (
        <Panel
            title="Articles à réapprovisionner"
            link={<Link to="/reapprovisionnement">Préparer le message</Link>}
        >
            {error ? (
                <ErrorAlert error={error} onRetry={() => void refetch()} />
            ) : !groups ? (
                <p role="status">Chargement…</p>
            ) : groups.length === 0 ? (
                <p>Aucun article à réapprovisionner.</p>
            ) : (
                groups.map(({ title, items }) => (
                    <div key={title}>
                        <h3>{title}</h3>
                        <ul>
                            {items.map((item, index) => (
                                <li key={index}>{item}</li>
                            ))}
                        </ul>
                    </div>
                ))
            )}
        </Panel>
    )
}
