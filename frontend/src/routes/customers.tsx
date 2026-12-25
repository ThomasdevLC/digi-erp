import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { CustomerForm } from '@/components/CustomerForm'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Icon } from '@/components/Icon'
import { Pagination } from '@/components/Pagination'
import { SearchField } from '@/components/SearchField'
import { SortableHeaders } from '@/components/SortableHeaders'
import { useCustomers } from '@/hooks/useCustomers'
import { checkAccess } from '@/lib/access'
import { formatNumber } from '@/lib/format'
import { customerSearchSchema } from '@/schemas/customer.schema'
import type { CustomerSort } from '@/schemas/customer.schema'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

const COLUMNS: { label: string; sort?: CustomerSort }[] = [
    { label: 'Nom', sort: 'LASTNAME' },
    { label: 'Prénom', sort: 'FIRSTNAME' },
    { label: 'Email', sort: 'EMAIL' },
    { label: 'Téléphone' },
    { label: 'Fiche' },
]

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/clients',
    validateSearch: customerSearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/clients'),
    component: CustomersPage,
})

function CustomersPage() {
    const search = Route.useSearch()
    const navigate = Route.useNavigate()
    const customers = useCustomers(search)
    const [creating, setCreating] = useState(false)

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Clients</h1>
                    <p>Retrouvez les clients, leurs adresses et leurs commandes</p>
                </div>
            </div>
            {creating && (
                <CustomerForm
                    onSaved={({ id }) =>
                        void navigate({
                            to: '/clients/$customerId',
                            params: { customerId: String(id) },
                        })
                    }
                    onClose={() => setCreating(false)}
                />
            )}
            <section className="panel" aria-label="Clients">
                <div className="toolbar">
                    <SearchField
                        label="Rechercher par nom, prénom ou email"
                        placeholder="Rechercher par nom, prénom ou email"
                        value={search.search ?? ''}
                        onSearch={(text) =>
                            void navigate({
                                search: { ...search, search: text || undefined, page: undefined },
                                replace: true,
                            })
                        }
                    />
                    <button
                        type="button"
                        className="button-accent button-small"
                        onClick={() => setCreating(true)}
                    >
                        <Icon name="plus" size={16} />
                        Créer un client
                    </button>
                </div>
                {customers.isPending && <p role="status">Chargement…</p>}
                {customers.isError && (
                    <ErrorAlert error={customers.error} onRetry={() => void customers.refetch()} />
                )}
                {customers.data?.content.length === 0 && <p role="status">Aucun client trouvé.</p>}
                {customers.data && customers.data.content.length > 0 && (
                    <Table aria-busy={customers.isFetching}>
                        <caption>
                            {formatNumber(customers.data.totalElements)} client(s) trouvé(s)
                        </caption>
                        <thead>
                            <SortableHeaders
                                columns={COLUMNS}
                                sort={search.sort ?? 'LASTNAME'}
                                direction={search.direction ?? 'ASC'}
                                onSort={(sort, direction) =>
                                    void navigate({
                                        search: { ...search, sort, direction, page: undefined },
                                    })
                                }
                            />
                        </thead>
                        <tbody>
                            {customers.data.content.map((customer) => (
                                <tr key={customer.id}>
                                    <td>{customer.lastname}</td>
                                    <td>{customer.firstname}</td>
                                    <td>{customer.email}</td>
                                    <td>{customer.phone}</td>
                                    <td>
                                        <Link
                                            to="/clients/$customerId"
                                            params={{ customerId: String(customer.id) }}
                                            aria-label={`Ouvrir la fiche de ${customer.firstname} ${customer.lastname}`}
                                        >
                                            Ouvrir
                                        </Link>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </Table>
                )}
                {customers.data && (
                    <Pagination
                        page={search.page ?? 1}
                        totalPages={customers.data.totalPages}
                        onChange={(page) => void navigate({ search: { ...search, page } })}
                    />
                )}
            </section>
        </>
    )
}
