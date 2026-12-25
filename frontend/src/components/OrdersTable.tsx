import type { ReactNode } from 'react'
import { Link } from '@tanstack/react-router'
import type { fetchOrders } from '@/api/orders.api'
import { formatDate, formatEuros, formatNumber } from '@/lib/format'
import { ORDER_STATUSES } from '@/schemas/order.schema'

interface OrdersTableProps {
    orders: Awaited<ReturnType<typeof fetchOrders>>
    headers: ReactNode
}

export const OrdersTable = ({ orders, headers }: OrdersTableProps) => (
    <table>
        <caption>{formatNumber(orders.totalElements)} commande(s) trouvée(s)</caption>
        <thead>{headers}</thead>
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
                    <td>
                        {order.customerFirstname} {order.customerLastname}
                    </td>
                    <td>{ORDER_STATUSES[order.status]}</td>
                    <td>{formatDate(order.createdAt)}</td>
                    <td>{formatNumber(order.totalPoints)}</td>
                    <td>{formatEuros(order.totalValueCents)}</td>
                    <td>{order.trackingNumber}</td>
                </tr>
            ))}
        </tbody>
    </table>
)
