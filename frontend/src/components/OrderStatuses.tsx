import { useOrders } from '@/hooks/useOrders'
import { formatNumber } from '@/lib/format'
import { ORDER_STATUSES } from '@/schemas/order.schema'
import { ErrorAlert } from './ErrorAlert'
import dashboard from './Dashboard.module.css'
import styles from './OrderStatuses.module.css'

export function OrderStatuses() {
    const queries = {
        DONE: useOrders({ status: 'DONE' }),
        ONGOING: useOrders({ status: 'ONGOING' }),
        PENDING: useOrders({ status: 'PENDING' }),
    }
    const all = Object.values(queries)
    const failed = all.find(({ isError }) => isError)
    const isLoaded = all.every(({ data }) => data)
    const statuses = (['DONE', 'ONGOING', 'PENDING'] as const).map((status) => ({
        status,
        count: queries[status].data?.totalElements ?? 0,
    }))

    return (
        <section className="panel" aria-labelledby="order-statuses-title">
            <header className={dashboard.header}>
                <h2 id="order-statuses-title">Statut des commandes</h2>
            </header>
            <div className={dashboard.body}>
                {failed ? (
                    <ErrorAlert
                        error={failed.error}
                        onRetry={() => all.forEach(({ refetch }) => void refetch())}
                    />
                ) : isLoaded ? (
                    <Breakdown statuses={statuses} />
                ) : (
                    <p role="status">Chargement…</p>
                )}
            </div>
        </section>
    )
}

interface BreakdownProps {
    statuses: { status: keyof typeof ORDER_STATUSES; count: number }[]
}

function Breakdown({ statuses }: BreakdownProps) {
    const total = statuses.reduce((sum, { count }) => sum + count, 0)
    const percent = (count: number) => (total === 0 ? 0 : (count / total) * 100)

    return (
        <>
            <div className={styles.ring}>
                <svg viewBox="0 0 100 100" aria-hidden="true">
                    {statuses.map(({ status, count }, index) => {
                        const before = statuses
                            .slice(0, index)
                            .reduce((sum, previous) => sum + percent(previous.count), 0)
                        return (
                            count > 0 && (
                                <circle
                                    key={status}
                                    className={styles[status]}
                                    cx="50"
                                    cy="50"
                                    r="40"
                                    pathLength="100"
                                    strokeDasharray={`${percent(count)} 100`}
                                    strokeDashoffset={-before}
                                />
                            )
                        )
                    })}
                </svg>
                <p>
                    <strong>{formatNumber(total)}</strong>
                    au total
                </p>
            </div>
            <ul className={styles.legend}>
                {statuses.map(({ status, count }) => (
                    <li key={status}>
                        <span className={`${styles.key} ${styles[status]}`} />
                        <span>{ORDER_STATUSES[status]}</span>
                        <strong>{formatNumber(count)}</strong>
                        <span className={styles.percent}>{Math.round(percent(count))} %</span>
                    </li>
                ))}
            </ul>
        </>
    )
}
