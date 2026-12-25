import type { UseQueryResult } from '@tanstack/react-query'
import type { History } from '@/schemas/customer.schema'
import { HistoryTable } from './HistoryTable'
import { QueryStatus } from './QueryStatus'

// Folded: useful from time to time only
export const HistoryPanel = ({ history }: { history: UseQueryResult<History> }) => (
    <details className="panel history">
        <summary>Historique</summary>
        <QueryStatus query={history} loading="Chargement de l’historique…" />
        {history.data && <HistoryTable entries={history.data} />}
    </details>
)
