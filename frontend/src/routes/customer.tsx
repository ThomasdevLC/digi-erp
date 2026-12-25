import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { CustomerForm } from '@/components/CustomerForm'
import { ErrorAlert } from '@/components/ErrorAlert'
import { HistoryTable } from '@/components/HistoryTable'
import { useCustomer, useCustomerHistory, useDeleteCustomer } from '@/hooks/useCustomers'
import { checkAccess } from '@/lib/access'
import { formatDate } from '@/lib/format'
import { CIVILITIES } from '@/schemas/customer.schema'
import type { Customer } from '@/schemas/customer.schema'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/clients/$customerId',
    beforeLoad: ({ context }) => checkAccess(context.user, '/clients'),
    component: CustomerPage,
})

function CustomerPage() {
    const { customerId } = Route.useParams()
    const customer = useCustomer(customerId)

    return (
        <>
            <Link to="/clients">Retour aux clients</Link>
            {customer.isPending && <p role="status">Chargement…</p>}
            {customer.isError && (
                <ErrorAlert error={customer.error} onRetry={() => void customer.refetch()} />
            )}
            {customer.data && <CustomerDetail key={customerId} customer={customer.data} />}
        </>
    )
}

function CustomerDetail({ customer }: { customer: Customer }) {
    const navigate = Route.useNavigate()
    const history = useCustomerHistory(String(customer.id))
    const deletion = useDeleteCustomer()
    const [editing, setEditing] = useState(false)
    const name = `${customer.firstname} ${customer.lastname}`

    const remove = () => {
        if (!window.confirm(`Supprimer définitivement la fiche de ${name} ?`)) return
        deletion.mutate(customer.id, { onSuccess: () => void navigate({ to: '/clients' }) })
    }

    return (
        <>
            <h1>
                {customer.civility && `${CIVILITIES[customer.civility]} `}
                {name}
            </h1>
            {editing ? (
                <CustomerForm
                    customer={customer}
                    onSaved={() => setEditing(false)}
                    onCancel={() => setEditing(false)}
                />
            ) : (
                <>
                    <dl>
                        <dt>Email</dt>
                        <dd>{customer.email ?? 'Non renseigné'}</dd>
                        <dt>Téléphone</dt>
                        <dd>{customer.phone ?? 'Non renseigné'}</dd>
                        <dt>Dernière modification</dt>
                        <dd>
                            {formatDate(customer.updatedAt)} par {customer.updatedBy}
                        </dd>
                    </dl>
                    <h2>Adresses</h2>
                    <ul>
                        {customer.addresses.map((address) => (
                            <li key={address.id}>
                                {[
                                    `${address.streetNumber} ${address.streetName}`,
                                    address.addition1,
                                    address.addition2,
                                    address.addition3,
                                    `${address.postalCode} ${address.townName}`,
                                ]
                                    .filter(Boolean)
                                    .join(', ')}
                            </li>
                        ))}
                    </ul>
                    <button type="button" onClick={() => setEditing(true)}>
                        Modifier
                    </button>
                    <button type="button" disabled={deletion.isPending} onClick={remove}>
                        Supprimer
                    </button>
                    {deletion.error && <ErrorAlert error={deletion.error} />}
                </>
            )}
            <h2>Historique</h2>
            {history.isPending && <p role="status">Chargement de l’historique…</p>}
            {history.isError && (
                <ErrorAlert error={history.error} onRetry={() => void history.refetch()} />
            )}
            {history.data && <HistoryTable entries={history.data} />}
        </>
    )
}
