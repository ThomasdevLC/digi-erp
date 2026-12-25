import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { CreateButton } from '@/components/CreateButton'
import { CustomerForm } from '@/components/CustomerForm'
import { PageHeader } from '@/components/PageHeader'
import { PagedList } from '@/components/PagedList'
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
            <PageHeader
                title="Clients"
                subtitle="Retrouvez les clients, leurs adresses et leurs commandes"
            />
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
                        value={search.search ?? ''}
                        onSearch={(text) =>
                            void navigate({
                                search: { ...search, search: text || undefined, page: undefined },
                                replace: true,
                            })
                        }
                    />
                    <CreateButton label="Créer un client" onClick={() => setCreating(true)} />
                </div>
                <PagedList
                    query={customers}
                    page={search.page ?? 1}
                    empty="Aucun client trouvé."
                    onPageChange={(page) => void navigate({ search: { ...search, page } })}
                >
                    {(data) => (
                        <Table
                            aria-busy={customers.isFetching}
                            caption={`${formatNumber(data.totalElements)} client(s) trouvé(s)`}
                        >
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
                                {data.content.map((customer) => (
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
                </PagedList>
            </section>
        </>
    )
}
