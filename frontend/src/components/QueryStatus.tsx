import type { UseQueryResult } from '@tanstack/react-query'
import { ErrorAlert } from './ErrorAlert'

interface QueryStatusProps {
    query: Pick<UseQueryResult, 'isPending' | 'error' | 'refetch'>
    loading?: string
}

// Until the data are there, and when they could not be read
export function QueryStatus({ query, loading = 'Chargement…' }: QueryStatusProps) {
    if (query.isPending) return <p role="status">{loading}</p>
    return query.error && <ErrorAlert error={query.error} onRetry={() => void query.refetch()} />
}
