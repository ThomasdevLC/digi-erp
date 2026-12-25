import { useId } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { OrdersTable } from '@/components/OrdersTable'
import { Pagination } from '@/components/Pagination'
import { SearchField } from '@/components/SearchField'
import { SortableHeaders } from '@/components/SortableHeaders'
import { useOrders } from '@/hooks/useOrders'
import { checkAccess } from '@/lib/access'
import { ORDER_STATUSES, orderSearchSchema } from '@/schemas/order.schema'
import type { OrderSearch, OrderSort } from '@/schemas/order.schema'
import { Route as authenticatedRoute } from './authenticated'

const COLUMNS: { label: string; sort?: OrderSort }[] = [
    { label: 'Numéro', sort: 'NUMBER' },
    { label: 'Client', sort: 'CUSTOMER' },
    { label: 'Statut' },
    { label: 'Créée le' },
    { label: 'Points' },
    { label: 'Valeur' },
    { label: 'Suivi' },
]

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/commandes',
    validateSearch: orderSearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/commandes'),
    component: OrdersPage,
})

function OrdersPage() {
    const statusId = useId()
    const search = Route.useSearch()
    const navigate = Route.useNavigate()
    const orders = useOrders(search)

    return (
        <>
            <h1>Commandes</h1>
            <Link to="/commandes/nouvelle" className="button button-accent">
                Créer une commande
            </Link>
            <SearchField
                label="Rechercher par numéro ou nom du client"
                value={search.search ?? ''}
                onSearch={(text) =>
                    void navigate({
                        search: { ...search, search: text || undefined, page: undefined },
                        replace: true,
                    })
                }
            />
            <div className="field">
                <label htmlFor={statusId}>Statut</label>
                <select
                    id={statusId}
                    value={search.status ?? ''}
                    onChange={(event) =>
                        void navigate({
                            search: {
                                ...search,
                                status: (event.target.value || undefined) as OrderSearch['status'],
                                page: undefined,
                            },
                        })
                    }
                >
                    <option value="">Tous</option>
                    {Object.entries(ORDER_STATUSES).map(([status, label]) => (
                        <option key={status} value={status}>
                            {label}
                        </option>
                    ))}
                </select>
            </div>
            {orders.isPending && <p role="status">Chargement…</p>}
            {orders.isError && (
                <ErrorAlert error={orders.error} onRetry={() => void orders.refetch()} />
            )}
            {orders.data?.content.length === 0 && <p role="status">Aucune commande trouvée.</p>}
            {orders.data && orders.data.content.length > 0 && (
                <OrdersTable
                    orders={orders.data}
                    headers={
                        <SortableHeaders
                            columns={COLUMNS}
                            sort={search.sort ?? 'NUMBER'}
                            direction={search.direction ?? 'DESC'}
                            onSort={(sort, direction) =>
                                void navigate({
                                    search: { ...search, sort, direction, page: undefined },
                                })
                            }
                        />
                    }
                />
            )}
            {orders.data && (
                <Pagination
                    page={search.page ?? 1}
                    totalPages={orders.data.totalPages}
                    onChange={(page) => void navigate({ search: { ...search, page } })}
                />
            )}
        </>
    )
}
