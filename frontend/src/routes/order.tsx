import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { HistoryTable } from '@/components/HistoryTable'
import { OrderCommunication } from '@/components/OrderCommunication'
import { OrderForm } from '@/components/OrderForm'
import { OrderPackaging } from '@/components/OrderPackaging'
import { OrderTracking } from '@/components/OrderTracking'
import { useCustomer } from '@/hooks/useCustomers'
import { useOrder, useOrderHistory } from '@/hooks/useOrders'
import { checkAccess } from '@/lib/access'
import { formatAddress, formatDate, formatEuros, formatNumber } from '@/lib/format'
import type { Order } from '@/schemas/order.schema'
import { Route as authenticatedRoute } from './authenticated'
import { StatusBadge } from '@/components/StatusBadge'
import { Table } from '@/components/Table'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/commandes/$orderId',
    beforeLoad: ({ context }) => checkAccess(context.user, '/commandes'),
    component: OrderPage,
})

function OrderPage() {
    const { orderId } = Route.useParams()
    const order = useOrder(orderId)
    const history = useOrderHistory(orderId)

    return (
        <>
            <Link to="/commandes">Retour aux commandes</Link>
            {order.isPending && <p role="status">Chargement…</p>}
            {order.isError && (
                <ErrorAlert error={order.error} onRetry={() => void order.refetch()} />
            )}
            {order.data && <OrderDetail key={orderId} order={order.data} />}
            {order.data && (
                <>
                    <h2>Historique</h2>
                    {history.isPending && <p role="status">Chargement de l’historique…</p>}
                    {history.isError && (
                        <ErrorAlert error={history.error} onRetry={() => void history.refetch()} />
                    )}
                    {history.data && <HistoryTable entries={history.data} />}
                </>
            )}
        </>
    )
}

function OrderDetail({ order }: { order: Order }) {
    const [editing, setEditing] = useState(false)

    return (
        <>
            <h1>Commande {order.id}</h1>
            {editing ? (
                <OrderEdition order={order} onClose={() => setEditing(false)} />
            ) : (
                <>
                    <dl>
                        <dt>Statut</dt>
                        <dd>
                            <StatusBadge status={order.status} />
                        </dd>
                        <dt>Client</dt>
                        <dd>
                            <Link
                                to="/clients/$customerId"
                                params={{ customerId: String(order.customerId) }}
                            >
                                {order.customerFirstname} {order.customerLastname}
                            </Link>
                        </dd>
                        <dt>Adresse de livraison</dt>
                        <dd>{formatAddress(order.deliveryAddress)}</dd>
                        <dt>Commentaire</dt>
                        <dd>{order.comment ?? 'Aucun'}</dd>
                        <dt>Créée le</dt>
                        <dd>{formatDate(order.createdAt)}</dd>
                        {order.processedAt && (
                            <>
                                <dt>En préparation depuis le</dt>
                                <dd>{formatDate(order.processedAt)}</dd>
                            </>
                        )}
                        {order.shippedAt && (
                            <>
                                <dt>Expédiée le</dt>
                                <dd>{formatDate(order.shippedAt)}</dd>
                            </>
                        )}
                        <dt>Dernière modification</dt>
                        <dd>
                            {formatDate(order.updatedAt)} par {order.updatedBy}
                        </dd>
                    </dl>
                    <OrderLines order={order} />
                    {order.status === 'PENDING' && (
                        <button type="button" onClick={() => setEditing(true)}>
                            Modifier
                        </button>
                    )}
                    <h2>Conditionnement</h2>
                    <OrderPackaging order={order} />
                    <h2>Suivi</h2>
                    <OrderTracking order={order} />
                    <h2>Communication</h2>
                    <OrderCommunication order={order} />
                </>
            )}
        </>
    )
}

const OrderLines = ({ order }: { order: Order }) => (
    <Table>
        <caption>Articles commandés</caption>
        <thead>
            <tr>
                <th scope="col">Article</th>
                <th scope="col">Quantité</th>
                <th scope="col">Points</th>
                <th scope="col">Valeur</th>
            </tr>
        </thead>
        <tbody>
            {order.lines.map((line) => (
                <tr key={line.itemId}>
                    <td>{line.itemName}</td>
                    <td>{formatNumber(line.quantity)}</td>
                    <td>{formatNumber(line.totalPoints)}</td>
                    <td>{formatEuros(line.totalValueCents)}</td>
                </tr>
            ))}
        </tbody>
        <tfoot>
            <tr>
                <th scope="row" colSpan={2}>
                    Total
                </th>
                <td>{formatNumber(order.totalPoints)}</td>
                <td>{formatEuros(order.totalValueCents)}</td>
            </tr>
        </tfoot>
    </Table>
)

// The addresses of the customer are only needed to change the order
function OrderEdition({ order, onClose }: { order: Order; onClose: () => void }) {
    const customer = useCustomer(String(order.customerId))

    if (customer.isPending) return <p role="status">Chargement…</p>
    if (customer.isError) {
        return <ErrorAlert error={customer.error} onRetry={() => void customer.refetch()} />
    }
    return <OrderForm customer={customer.data} order={order} onSaved={onClose} onCancel={onClose} />
}
