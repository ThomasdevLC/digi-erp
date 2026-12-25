import type { ReactNode } from 'react'
import { Link } from '@tanstack/react-router'
import type { fetchOrders } from '@/api/orders.api'
import { formatDate, formatEuros, formatNumber } from '@/lib/format'
import { StatusBadge } from './StatusBadge'
import { Table } from './Table'

const COLUMNS = ['Numéro', 'Statut', 'Créée le', 'Points', 'Valeur', 'Suivi']

interface OrdersTableProps {
    orders: Awaited<ReturnType<typeof fetchOrders>>
    // Without it, these are the orders of a single customer
    sortableHeaders?: ReactNode
}

export const OrdersTable = ({ orders, sortableHeaders }: OrdersTableProps) => (
    <Table
        caption={`${formatNumber(orders.totalElements)} commande(s) trouvée(s)`}
        columns={sortableHeaders ? undefined : COLUMNS}
    >
        {sortableHeaders && <thead>{sortableHeaders}</thead>}
        <tbody>
            {orders.content.map((order) => (
                <tr key={order.id}>
                    <td>
                        <Link
                            to="/commandes/$orderId"
                            params={{ orderId: String(order.id) }}
                            aria-label={`Ouvrir la commande ${order.id}`}
                        >
                            {order.id}
                        </Link>
                    </td>
                    {sortableHeaders && (
                        <td>
                            {order.customerFirstname} {order.customerLastname}
                        </td>
                    )}
                    <td>
                        <StatusBadge status={order.status} />
                    </td>
                    <td>{formatDate(order.createdAt)}</td>
                    <td>{formatNumber(order.totalPoints)}</td>
                    <td>{formatEuros(order.totalValueCents)}</td>
                    <td>{order.trackingNumber}</td>
                </tr>
            ))}
        </tbody>
    </Table>
)
