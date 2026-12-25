import { useEffect, useState } from 'react'
import { createRoute } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Field } from '@/components/Field'
import { useStocks } from '@/hooks/useStocks'
import { checkAccess } from '@/lib/access'
import { stockSearchSchema } from '@/schemas/stock.schema'
import type { StockSort } from '@/schemas/stock.schema'
import { Route as authenticatedRoute } from './authenticated'

const SEARCH_DELAY_MS = 300
const MM3_PER_CM3 = 1000

const COLUMNS: { label: string; sort?: StockSort }[] = [
    { label: 'Article', sort: 'NAME' },
    { label: 'Quantité', sort: 'QUANTITY' },
    { label: 'Points', sort: 'POINTS' },
    { label: 'Poids (g)', sort: 'WEIGHT' },
    { label: 'Dimensions (mm)' },
    { label: 'Volume (cm³)' },
]

const formatNumber = (value: number) => value.toLocaleString('fr-FR')

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/stocks',
    validateSearch: stockSearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/stocks'),
    component: StocksPage,
})

function StocksPage() {
    const search = Route.useSearch()
    const { name = '', sort = 'NAME', direction = 'ASC', page = 1 } = search
    const navigate = Route.useNavigate()
    const stocks = useStocks(search)
    const [typedName, setTypedName] = useState(name)

    useEffect(() => {
        const timer = setTimeout(() => {
            const newName = typedName.trim() || undefined
            void navigate({
                search: (previous) =>
                    previous.name === newName
                        ? previous
                        : { ...previous, name: newName, page: undefined },
                replace: true,
            })
        }, SEARCH_DELAY_MS)
        return () => clearTimeout(timer)
    }, [typedName, navigate])

    const sortBy = (newSort: StockSort) =>
        navigate({
            search: {
                ...search,
                sort: newSort,
                direction: newSort === sort && direction === 'ASC' ? 'DESC' : 'ASC',
                page: undefined,
            },
        })

    const goTo = (newPage: number) => navigate({ search: { ...search, page: newPage } })

    return (
        <>
            <h1>Stocks</h1>
            <Field
                label="Rechercher un article"
                type="search"
                value={typedName}
                onChange={(event) => setTypedName(event.target.value)}
            />
            {stocks.isPending && <p role="status">Chargement…</p>}
            {stocks.isError && (
                <ErrorAlert error={stocks.error} onRetry={() => void stocks.refetch()} />
            )}
            {stocks.data?.content.length === 0 && <p role="status">Aucun article trouvé.</p>}
            {stocks.data && stocks.data.content.length > 0 && (
                <table aria-busy={stocks.isFetching}>
                    <caption>
                        {formatNumber(stocks.data.totalElements)} article(s) trouvé(s)
                    </caption>
                    <thead>
                        <tr>
                            {COLUMNS.map((column) => (
                                <th
                                    key={column.label}
                                    scope="col"
                                    aria-sort={
                                        column.sort !== sort
                                            ? undefined
                                            : direction === 'ASC'
                                              ? 'ascending'
                                              : 'descending'
                                    }
                                >
                                    {column.sort ? (
                                        <button
                                            type="button"
                                            onClick={() => void sortBy(column.sort!)}
                                        >
                                            {column.label}
                                        </button>
                                    ) : (
                                        column.label
                                    )}
                                </th>
                            ))}
                        </tr>
                    </thead>
                    <tbody>
                        {stocks.data.content.map((stock) => (
                            <tr key={stock.id}>
                                <td>{stock.itemName}</td>
                                <td>{formatNumber(stock.quantity)}</td>
                                <td>{formatNumber(stock.points)}</td>
                                <td>{formatNumber(stock.weightGrams)}</td>
                                <td>
                                    {stock.lengthMm} × {stock.widthMm} × {stock.heightMm}
                                </td>
                                <td>{formatNumber(stock.volumeMm3 / MM3_PER_CM3)}</td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            )}
            {stocks.data && (stocks.data.totalPages > 1 || page > 1) && (
                <nav aria-label="Pagination">
                    <button type="button" disabled={page <= 1} onClick={() => void goTo(page - 1)}>
                        Page précédente
                    </button>
                    <span>
                        Page {page} sur {Math.max(stocks.data.totalPages, 1)}
                    </span>
                    <button
                        type="button"
                        disabled={page >= stocks.data.totalPages}
                        onClick={() => void goTo(page + 1)}
                    >
                        Page suivante
                    </button>
                </nav>
            )}
        </>
    )
}
