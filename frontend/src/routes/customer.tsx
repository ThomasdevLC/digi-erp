import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { Avatar } from '@/components/Avatar'
import { CustomerForm } from '@/components/CustomerForm'
import { CustomerOrders } from '@/components/CustomerOrders'
import { ErrorAlert } from '@/components/ErrorAlert'
import { HistoryPanel } from '@/components/HistoryPanel'
import { Panel } from '@/components/Panel'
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
            {editing && <CustomerForm customer={customer} onClose={() => setEditing(false)} />}
            <div className="page-header">
                <div>
                    <div className="page-title">
                        <Avatar name={name} isLarge />
                        <h1>
                            {customer.civility && `${CIVILITIES[customer.civility]} `}
                            {name}
                        </h1>
                    </div>
                    <p className="note">
                        Dernière modification : {formatDate(customer.updatedAt)} par{' '}
                        {customer.updatedBy}
                    </p>
                </div>
                <div className="actions">
                    <button
                        type="button"
                        className="button-quiet button-danger"
                        disabled={deletion.isPending}
                        onClick={() => void remove()}
                    >
                        Supprimer
                    </button>
                    <button type="button" onClick={() => setEditing(true)}>
                        Modifier
                    </button>
                    <Link
                        to="/commandes/nouvelle"
                        search={{ client: customer.id }}
                        className="button button-accent"
                    >
                        Créer une commande
                    </Link>
                </div>
            </div>
            {deletion.error && <ErrorAlert error={deletion.error} />}
            <div className="split split-reversed">
                <Panel title="Coordonnées">
                    <dl className="details">
                        <dt>Email</dt>
                        <dd>{customer.email ?? 'Non renseigné'}</dd>
                        <dt>Téléphone</dt>
                        <dd>{customer.phone ?? 'Non renseigné'}</dd>
                        <dt>{customer.addresses.length > 1 ? 'Adresses' : 'Adresse'}</dt>
                        {customer.addresses.map((address) => (
                            <dd key={address.id}>{formatAddress(address)}</dd>
                        ))}
                    </dl>
                </Panel>
                <CustomerOrders customerId={customer.id} />
            </div>
            <HistoryPanel history={history} />
        </>
    )
}
