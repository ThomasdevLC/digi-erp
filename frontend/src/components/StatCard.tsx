import type { ReactNode } from 'react'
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
    error?: unknown
    onRetry?: () => void
}

export const StatCard = ({ icon, label, value, hint, error, onRetry }: StatCardProps) => (
    <section className={styles.card} aria-label={label}>
        <h2>
            <span className={styles.icon}>
                <Icon name={icon} />
            </span>
            {label}
        </h2>
        {error ? (
            <ErrorAlert error={error} onRetry={onRetry} />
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
        <span>
            {gap === 0 ? same : `${gap > 0 ? '+' : ''}${gap.toLocaleString('fr-FR')} ${since}`}
        </span>
    </span>
)
