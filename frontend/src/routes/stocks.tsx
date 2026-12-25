import { createRoute, Link } from '@tanstack/react-router'
import { DownloadButton } from '@/components/DownloadButton'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Pagination } from '@/components/Pagination'
import { SearchField } from '@/components/SearchField'
import { SortableHeaders } from '@/components/SortableHeaders'
import { useStocks } from '@/hooks/useStocks'
import { canOpen, checkAccess } from '@/lib/access'
import { formatNumber, formatVolume } from '@/lib/format'
import { stockSearchSchema } from '@/schemas/stock.schema'
import type { StockSort } from '@/schemas/stock.schema'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

const COLUMNS: { label: string; sort?: StockSort }[] = [
    { label: 'Article', sort: 'NAME' },
    { label: 'Quantité', sort: 'QUANTITY' },
    { label: 'Points', sort: 'POINTS' },
    { label: 'Poids (g)', sort: 'WEIGHT' },
    { label: 'Dimensions (mm)' },
    { label: 'Volume (cm³)' },
]

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/stocks',
    validateSearch: stockSearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/stocks'),
    component: StocksPage,
})

function StocksPage() {
    const search = Route.useSearch()
    const navigate = Route.useNavigate()
    const { user } = Route.useRouteContext()
    // Stock operators and administrators, as for inventories
    const canManage = canOpen(user, '/inventaires')
    const stocks = useStocks(search)

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Stocks</h1>
                    <p>Consultez les quantités disponibles</p>
                </div>
            </div>
            <section className="panel" aria-label="Stocks">
                <div className="toolbar">
                    <SearchField
                        label="Rechercher un article"
                        placeholder="Rechercher un article"
                        value={search.name ?? ''}
                        onSearch={(text) =>
                            void navigate({
                                search: { ...search, name: text || undefined, page: undefined },
                                replace: true,
                            })
                        }
                    />
                    {canManage && (
                        <div className="actions">
                            <DownloadButton
                                path="/documents/etat-des-stocks.pdf"
                                label="État des stocks (PDF)"
                            />
                            <DownloadButton
                                path="/documents/etat-des-stocks.csv"
                                label="État des stocks (CSV)"
                            />
                        </div>
                    )}
                </div>
                {stocks.isPending && <p role="status">Chargement…</p>}
                {stocks.isError && (
                    <ErrorAlert error={stocks.error} onRetry={() => void stocks.refetch()} />
                )}
                {stocks.data?.content.length === 0 && <p role="status">Aucun article trouvé.</p>}
                {stocks.data && stocks.data.content.length > 0 && (
                    <Table aria-busy={stocks.isFetching}>
                        <caption>
                            {formatNumber(stocks.data.totalElements)} article(s) trouvé(s)
                        </caption>
                        <thead>
                            <SortableHeaders
                                columns={COLUMNS}
                                sort={search.sort ?? 'NAME'}
                                direction={search.direction ?? 'ASC'}
                                onSort={(sort, direction) =>
                                    void navigate({
                                        search: { ...search, sort, direction, page: undefined },
                                    })
                                }
                            />
                        </thead>
                        <tbody>
                            {stocks.data.content.map((stock) => (
                                <tr key={stock.id}>
                                    <td>
                                        {canManage ? (
                                            <Link
                                                to="/stocks/$stockId"
                                                params={{ stockId: String(stock.id) }}
                                            >
                                                {stock.itemName}
                                            </Link>
                                        ) : (
                                            stock.itemName
                                        )}
                                    </td>
                                    <td>
                                        {formatNumber(stock.quantity)}
                                        {stock.quantity === 0 && (
                                            <>
                                                {' '}
                                                <span className="shortage">Rupture</span>
                                            </>
                                        )}
                                    </td>
                                    <td>{formatNumber(stock.points)}</td>
                                    <td>{formatNumber(stock.weightGrams)}</td>
                                    <td>
                                        {stock.lengthMm} × {stock.widthMm} × {stock.heightMm}
                                    </td>
                                    <td>{formatVolume(stock.volumeMm3)}</td>
                                </tr>
                            ))}
                        </tbody>
                    </Table>
                )}
                {stocks.data && (
                    <Pagination
                        page={search.page ?? 1}
                        totalPages={stocks.data.totalPages}
                        onChange={(page) => void navigate({ search: { ...search, page } })}
                    />
                )}
            </section>
        </>
    )
}
