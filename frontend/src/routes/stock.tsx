import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { HistoryTable } from '@/components/HistoryTable'
import { Pagination } from '@/components/Pagination'
import { StockCorrectionForm } from '@/components/StockCorrectionForm'
import { useMovements, useStock } from '@/hooks/useStocks'
import { checkAccess } from '@/lib/access'
import { formatNumber } from '@/lib/format'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/stocks/$stockId',
    // Open to the same roles as inventories, unlike the list of stocks
    beforeLoad: ({ context }) => checkAccess(context.user, '/inventaires'),
    component: StockPage,
})

function StockPage() {
    const { stockId } = Route.useParams()
    const stock = useStock(stockId)

    return (
        <>
            <Link to="/stocks">Retour aux stocks</Link>
            {stock.isPending && <p role="status">Chargement…</p>}
            {stock.isError && (
                <ErrorAlert error={stock.error} onRetry={() => void stock.refetch()} />
            )}
            {stock.data && (
                <>
                    <h1>{stock.data.itemName}</h1>
                    <dl>
                        <dt>Quantité en stock</dt>
                        <dd>{formatNumber(stock.data.quantity)}</dd>
                    </dl>
                    <h2>Corriger la quantité</h2>
                    <StockCorrectionForm key={stockId} stock={stock.data} />
                    <h2>Mouvements</h2>
                    <Movements key={`movements-${stockId}`} stockId={stockId} />
                </>
            )}
        </>
    )
}

function Movements({ stockId }: { stockId: string }) {
    const [page, setPage] = useState(1)
    const movements = useMovements(stockId, page)

    if (movements.isPending) return <p role="status">Chargement des mouvements…</p>
    if (movements.isError) {
        return <ErrorAlert error={movements.error} onRetry={() => void movements.refetch()} />
    }
    return (
        <>
            <HistoryTable entries={movements.data.content} />
            <Pagination page={page} totalPages={movements.data.totalPages} onChange={setPage} />
        </>
    )
}
