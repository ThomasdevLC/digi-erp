import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { CustomerForm } from '@/components/CustomerForm'
import { CustomerOrders } from '@/components/CustomerOrders'
import { ErrorAlert } from '@/components/ErrorAlert'
import { HistoryTable } from '@/components/HistoryTable'
import { useConfirm } from '@/hooks/useConfirm'
import { useCustomer, useCustomerHistory, useDeleteCustomer } from '@/hooks/useCustomers'
import { checkAccess } from '@/lib/access'
import { formatAddress, formatDate } from '@/lib/format'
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
    const { confirm, dialog } = useConfirm()
    const [editing, setEditing] = useState(false)
    const name = `${customer.firstname} ${customer.lastname}`

    const remove = async () => {
        const confirmed = await confirm({
            title: 'Êtes-vous sûr de vouloir supprimer ce client ?',
            message: `La fiche de ${name} sera supprimée définitivement.`,
            danger: true,
        })
        if (!confirmed) return
        deletion.mutate(customer.id, { onSuccess: () => void navigate({ to: '/clients' }) })
    }

    return (
        <>
            {dialog}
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
                            <li key={address.id}>{formatAddress(address)}</li>
                        ))}
                    </ul>
                    <button type="button" onClick={() => setEditing(true)}>
                        Modifier
                    </button>
                    <button
                        type="button"
                        className="button-danger"
                        disabled={deletion.isPending}
                        onClick={() => void remove()}
                    >
                        Supprimer
                    </button>
                    {deletion.error && <ErrorAlert error={deletion.error} />}
                </>
            )}
            <CustomerOrders customerId={customer.id} />
            <h2>Historique</h2>
            {history.isPending && <p role="status">Chargement de l’historique…</p>}
            {history.isError && (
                <ErrorAlert error={history.error} onRetry={() => void history.refetch()} />
            )}
            {history.data && <HistoryTable entries={history.data} />}
        </>
    )
}
