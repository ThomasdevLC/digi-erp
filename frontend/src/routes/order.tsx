import { useState } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { HistoryPanel } from '@/components/HistoryPanel'
import { OrderCommunication } from '@/components/OrderCommunication'
import { OrderForm } from '@/components/OrderForm'
import { OrderPackaging } from '@/components/OrderPackaging'
import { OrderTracking, ShipmentDialog } from '@/components/OrderTracking'
import { useCustomer } from '@/hooks/useCustomers'
import { useCalculatePackaging, useOrder, useOrderHistory } from '@/hooks/useOrders'
import { checkAccess } from '@/lib/access'
import { formatAddress, formatDate, formatEuros, formatNumber } from '@/lib/format'
import type { Order } from '@/schemas/order.schema'
import { Route as authenticatedRoute } from './authenticated'
import { StatusBadge } from '@/components/StatusBadge'
import { Panel } from '@/components/Panel'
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
            {order.data && <HistoryPanel history={history} />}
        </>
    )
}

// The top of the page offers the only next step of the order, which depends on its status
function OrderDetail({ order }: { order: Order }) {
    const [editing, setEditing] = useState(false)
    const [shipping, setShipping] = useState(false)
    const calculation = useCalculatePackaging(order.id)
    const packaging = (
        <Panel title="Conditionnement">
            <OrderPackaging order={order} calculation={calculation} />
        </Panel>
    )

    return (
        <>
            <div className="page-header">
                <div>
                    <div className="page-title">
                        <h1>Commande {order.id}</h1>
                        <StatusBadge status={order.status} />
                    </div>
                    <p className="note">
                        Dernière modification : {formatDate(order.updatedAt)} par {order.updatedBy}
                    </p>
                </div>
                {!editing && (
                    <div className="actions">
                        {order.status === 'PENDING' && (
                            <>
                                <button type="button" onClick={() => setEditing(true)}>
                                    Modifier
                                </button>
                                <button
                                    type="button"
                                    // The next step is then to validate the proposal
                                    className={calculation.data ? undefined : 'button-accent'}
                                    disabled={calculation.isPending}
                                    onClick={() => calculation.mutate()}
                                >
                                    {calculation.data
                                        ? 'Recalculer le conditionnement'
                                        : 'Calculer le conditionnement'}
                                </button>
                            </>
                        )}
                        {order.status === 'ONGOING' && (
                            <button
                                type="button"
                                className="button-accent"
                                onClick={() => setShipping(true)}
                            >
                                Expédier la commande
                            </button>
                        )}
                    </div>
                )}
            </div>
            {/* A refusal stays visible even if the status has changed */}
            {shipping && <ShipmentDialog order={order} onClose={() => setShipping(false)} />}
            {editing ? (
                <OrderEdition
                    order={order}
                    onClose={() => {
                        setEditing(false)
                        // The proposal was about the previous items
                        calculation.reset()
                    }}
                />
            ) : (
                <div className="split">
                    <div className="stack">
                        {order.status === 'PENDING' && !calculation.isIdle && packaging}
                        <Panel title="Articles commandés" isFlush>
                            <OrderLines order={order} />
                        </Panel>
                        {order.status !== 'PENDING' && packaging}
                    </div>
                    <div className="stack">
                        <DeliveryPanel order={order} />
                        <OrderCommunication order={order} />
                    </div>
                </div>
            )}
        </>
    )
}

const DeliveryPanel = ({ order }: { order: Order }) => (
    <Panel title="Livraison">
        <dl className="details">
            <dt>Client</dt>
            <dd>
                <Link to="/clients/$customerId" params={{ customerId: String(order.customerId) }}>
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
        </dl>
        {order.status !== 'PENDING' && <OrderTracking order={order} />}
    </Panel>
)

const OrderLines = ({ order }: { order: Order }) => (
    <Table aria-label="Articles commandés">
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
