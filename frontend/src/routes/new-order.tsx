import { createRoute, Link } from '@tanstack/react-router'
import { z } from 'zod'
import { fetchCustomers } from '@/api/customers.api'
import { ErrorAlert } from '@/components/ErrorAlert'
import { OrderForm } from '@/components/OrderForm'
import { Panel } from '@/components/Panel'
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
            <Link to="/commandes">Retour aux commandes</Link>
            <div className="page-header">
                <h1>Nouvelle commande</h1>
            </div>
            {client === undefined ? (
                <Panel title="Pour quel client ?">
                    <SearchSelect
                        name="customers"
                        label="Client"
                        placeholder="Rechercher par nom, prénom ou email"
                        fetchOptions={(search) => fetchCustomers({ search })}
                        optionLabel={({ firstname, lastname }) => `${firstname} ${lastname}`}
                        optionDetail={({ email }) => email}
                        value={null}
                        onChange={({ id }) => void navigate({ search: { client: id } })}
                    />
                </Panel>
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
                <>
                    <ErrorAlert error={customer.error} onRetry={() => void customer.refetch()} />
                    <Link to="/commandes/nouvelle">Changer de client</Link>
                </>
            )}
            {customer.data && (
                <OrderForm
                    customer={customer.data}
                    onSaved={({ id }) =>
                        void navigate({
                            to: '/commandes/$orderId',
                            params: { orderId: String(id) },
                        })
                    }
                    onChangeCustomer={() => void navigate({ search: {} })}
                    onCancel={() => void navigate({ to: '/commandes' })}
                />
            )}
        </>
    )
}
