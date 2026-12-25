import { createRoute, Link } from '@tanstack/react-router'
import { z } from 'zod'
import { fetchCustomers } from '@/api/customers.api'
import { ErrorAlert } from '@/components/ErrorAlert'
import { OrderForm } from '@/components/OrderForm'
import { SearchSelect } from '@/components/SearchSelect'
import { useCustomer } from '@/hooks/useCustomers'
import { checkAccess } from '@/lib/access'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/commandes/nouvelle',
    validateSearch: z.object({ client: z.number().int().optional().catch(undefined) }),
    beforeLoad: ({ context }) => checkAccess(context.user, '/commandes'),
    component: NewOrderPage,
})

function NewOrderPage() {
    const { client } = Route.useSearch()
    const navigate = Route.useNavigate()

    return (
        <>
            <h1>Nouvelle commande</h1>
            {client === undefined ? (
                <SearchSelect
                    name="customers"
                    searchLabel="Rechercher un client (nom, prénom ou email)"
                    label="Client"
                    placeholder="Choisissez un client"
                    fetchOptions={(search) => fetchCustomers({ search })}
                    optionLabel={({ firstname, lastname, email }) =>
                        `${firstname} ${lastname}${email ? ` (${email})` : ''}`
                    }
                    value={null}
                    onChange={(customer) =>
                        customer && void navigate({ search: { client: customer.id } })
                    }
                />
            ) : (
                <NewOrderForm key={client} customerId={String(client)} />
            )}
        </>
    )
}

function NewOrderForm({ customerId }: { customerId: string }) {
    const navigate = Route.useNavigate()
    const customer = useCustomer(customerId)

    return (
        <>
            {customer.isPending && <p role="status">Chargement…</p>}
            {customer.isError && (
                <ErrorAlert error={customer.error} onRetry={() => void customer.refetch()} />
            )}
            {customer.data && (
                <p>
                    Client : {customer.data.firstname} {customer.data.lastname}
                </p>
            )}
            <Link to="/commandes/nouvelle">Changer de client</Link>
            {customer.data && (
                <OrderForm
                    customer={customer.data}
                    onSaved={({ id }) =>
                        void navigate({
                            to: '/commandes/$orderId',
                            params: { orderId: String(id) },
                        })
                    }
                    onCancel={() => void navigate({ to: '/commandes' })}
                />
            )}
        </>
    )
}
