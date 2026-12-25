import { useId } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { Icon } from '@/components/Icon'
import { OrdersTable } from '@/components/OrdersTable'
import { PageHeader } from '@/components/PageHeader'
import { PagedList } from '@/components/PagedList'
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
            <PageHeader
                title="Commandes"
                subtitle="Suivez les commandes, de leur création à leur expédition"
            />
            <section className="panel" aria-label="Commandes">
                <div className="toolbar">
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
                                        status: (event.target.value ||
                                            undefined) as OrderSearch['status'],
                                        page: undefined,
                                    },
                                })
                            }
                        >
                            <option value="">Tous les statuts</option>
                            {Object.entries(ORDER_STATUSES).map(([status, label]) => (
                                <option key={status} value={status}>
                                    {label}
                                </option>
                            ))}
                        </select>
                    </div>
                    <Link to="/commandes/nouvelle" className="button button-accent button-small">
                        <Icon name="plus" size={16} />
                        Créer une commande
                    </Link>
                </div>
                <PagedList
                    query={orders}
                    page={search.page ?? 1}
                    empty="Aucune commande trouvée."
                    onPageChange={(page) => void navigate({ search: { ...search, page } })}
                >
                    {(data) => (
                        <OrdersTable
                            orders={data}
                            sortableHeaders={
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
                </PagedList>
            </section>
        </>
    )
}
