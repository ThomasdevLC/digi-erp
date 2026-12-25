import type { UseQueryResult } from '@tanstack/react-query'
import type { History } from '@/schemas/customer.schema'
import { ErrorAlert } from './ErrorAlert'
import { HistoryTable } from './HistoryTable'

// Folded: useful from time to time only
export const HistoryPanel = ({ history }: { history: UseQueryResult<History> }) => (
    <details className="panel history">
        <summary>Historique</summary>
        {history.isPending && <p role="status">Chargement de l’historique…</p>}
        {history.isError && (
            <ErrorAlert error={history.error} onRetry={() => void history.refetch()} />
        )}
        {history.data && <HistoryTable entries={history.data} />}
    </details>
)
