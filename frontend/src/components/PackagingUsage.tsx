import { formatNumber } from '@/lib/format'
import type { ParcelStatistics } from '@/schemas/statistics.schema'
import styles from './PackagingUsage.module.css'

interface PackagingUsageProps {
    name: string
    // Missing while they load
    usages: ParcelStatistics['packagings'] | undefined
    isError: boolean
}

// The API follows a renamed packaging and refuses to delete a used one: names are enough
export function PackagingUsage({ name, usages, isError }: PackagingUsageProps) {
    if (isError) return 'Indisponible'
    if (!usages) return '…'

    const named = usages.filter(({ packagingName }) => packagingName !== null)
    const parcels = named.find(({ packagingName }) => packagingName === name)?.parcels ?? 0
    const max = Math.max(1, ...named.map((usage) => usage.parcels))

    return (
        <span className={styles.usage}>
            <span className={styles.track} aria-hidden="true">
                <span className={styles.bar} style={{ width: `${(parcels / max) * 100}%` }} />
            </span>
            {formatNumber(parcels)} colis
        </span>
    )
}
