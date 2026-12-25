import type { ReactNode } from 'react'
import { formatGap } from '@/lib/format'
import { ErrorAlert } from './ErrorAlert'
import { Icon } from './Icon'
import type { IconName } from './Icon'
import styles from './StatCard.module.css'

interface StatCardProps {
    icon: IconName
    label: string
    // Missing while it loads
    value?: string
    hint?: ReactNode
    query?: { error: unknown; refetch: () => unknown }
}

export const StatCard = ({ icon, label, value, hint, query }: StatCardProps) => (
    <section className={styles.card} aria-label={label}>
        <h2>
            <span className={styles.icon}>
                <Icon name={icon} />
            </span>
            {label}
        </h2>
        {query?.error ? (
            <ErrorAlert error={query.error} onRetry={() => void query.refetch()} />
        ) : value === undefined ? (
            <p role="status">Chargement…</p>
        ) : (
            <>
                <p className={styles.value}>{value}</p>
                {hint && <p className={styles.hint}>{hint}</p>}
            </>
        )}
    </section>
)

interface TrendProps {
    gap: number
    // "depuis hier" gives "+3 depuis hier"
    since: string
    same: string
}

export const Trend = ({ gap, since, same }: TrendProps) => (
    <span className={styles.trend} data-direction={Math.sign(gap)}>
        <Icon name={gap > 0 ? 'up' : gap < 0 ? 'down' : 'stable'} size={24} />
        <span>{gap === 0 ? same : `${formatGap(gap)} ${since}`}</span>
    </span>
)
