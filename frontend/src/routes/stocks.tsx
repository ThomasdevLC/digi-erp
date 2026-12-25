import { createRoute, Link } from '@tanstack/react-router'
import { DownloadButton } from '@/components/DownloadButton'
import { PageHeader } from '@/components/PageHeader'
import { PagedList } from '@/components/PagedList'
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
            <PageHeader title="Stocks" subtitle="Consultez les quantités disponibles" />
            <section className="panel" aria-label="Stocks">
                <div className="toolbar">
                    <SearchField
                        label="Rechercher un article"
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
                <PagedList
                    query={stocks}
                    page={search.page ?? 1}
                    empty="Aucun article trouvé."
                    onPageChange={(page) => void navigate({ search: { ...search, page } })}
                >
                    {(data) => (
                        <Table
                            aria-busy={stocks.isFetching}
                            caption={`${formatNumber(data.totalElements)} article(s) trouvé(s)`}
                        >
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
                                {data.content.map((stock) => (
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
                </PagedList>
            </section>
        </>
    )
}
