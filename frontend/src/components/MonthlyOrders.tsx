import { useParcelStatistics } from '@/hooks/useStatistics'
import { formatMonth, formatNumber } from '@/lib/format'
import { ErrorAlert } from './ErrorAlert'
import dashboard from './Dashboard.module.css'
import styles from './MonthlyOrders.module.css'

const MONTHS = [
    'Jan',
    'Fév',
    'Mar',
    'Avr',
    'Mai',
    'Juin',
    'Juil',
    'Août',
    'Sep',
    'Oct',
    'Nov',
    'Déc',
]
const STEPS = [4, 3, 2, 1, 0]

export function MonthlyOrders({ today }: { today: string }) {
    const year = today.slice(0, 4)
    const { data, error, refetch } = useParcelStatistics({ start: `${year}-01-01`, end: today })
    const total = data?.months.reduce((sum, { createdOrders }) => sum + createdOrders, 0)

    return (
        <section className="panel" aria-labelledby="monthly-orders-title">
            <header className={dashboard.header}>
                <div>
                    <h2 id="monthly-orders-title">Volume de commandes</h2>
                    <p>
                        Commandes créées par mois ({year})
                        {total !== undefined && ` - Total : ${formatNumber(total)}`}
                    </p>
                </div>
            </header>
            <div className={dashboard.body}>
                {error ? (
                    <ErrorAlert error={error} onRetry={() => void refetch()} />
                ) : !data ? (
                    <p role="status">Chargement…</p>
                ) : (
                    <>
                        <Chart values={data.months.map(({ createdOrders }) => createdOrders)} />
                        <div className="visually-hidden">
                            <table>
                                <caption>Commandes créées par mois en {year}</caption>
                                <thead>
                                    <tr>
                                        <th scope="col">Mois</th>
                                        <th scope="col">Commandes créées</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {data.months.map(({ month, createdOrders }) => (
                                        <tr key={month}>
                                            <td>{formatMonth(month)}</td>
                                            <td>{formatNumber(createdOrders)}</td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </>
                )}
            </div>
        </section>
    )
}

// One value per month since January, the coming months stay empty. Screen readers get the table.
function Chart({ values }: { values: number[] }) {
    const step = Math.max(1, Math.ceil(Math.max(...values) / STEPS[0]))
    const points = values.map((value, index) => ({
        value,
        x: (index / (MONTHS.length - 1)) * 100,
        y: 100 - (value / (step * STEPS[0])) * 100,
    }))
    const line = points.map(({ x, y }) => `${x},${y}`).join(' ')

    return (
        <div className={styles.chart} aria-hidden="true">
            <div className={styles.scale}>
                {STEPS.map((position) => (
                    <span key={position}>{formatNumber(position * step)}</span>
                ))}
            </div>
            <div className={styles.plot}>
                <svg viewBox="0 0 100 100" preserveAspectRatio="none">
                    <defs>
                        <linearGradient id="monthly-orders-fill" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0" stopColor="currentColor" stopOpacity="0.3" />
                            <stop offset="1" stopColor="currentColor" stopOpacity="0" />
                        </linearGradient>
                    </defs>
                    <polygon
                        points={`0,100 ${line} ${points.at(-1)!.x},100`}
                        fill="url(#monthly-orders-fill)"
                    />
                    <polyline points={line} />
                </svg>
                {points.map(({ value, x, y }, index) => (
                    <div key={index} className={styles.month} style={{ left: `${x}%` }}>
                        <span className={styles.point} style={{ top: `${y}%` }}>
                            <span className={styles.value}>
                                {MONTHS[index]} : {formatNumber(value)}
                            </span>
                        </span>
                    </div>
                ))}
            </div>
            <div className={styles.months}>
                {MONTHS.map((month) => (
                    <span key={month}>{month}</span>
                ))}
            </div>
        </div>
    )
}
