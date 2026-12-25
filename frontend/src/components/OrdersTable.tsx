import type { ReactNode } from 'react'
import { Link } from '@tanstack/react-router'
import type { fetchOrders } from '@/api/orders.api'
import { formatDate, formatEuros, formatNumber } from '@/lib/format'
import { StatusBadge } from './StatusBadge'
import { Table } from './Table'

interface OrdersTableProps {
    orders: Awaited<ReturnType<typeof fetchOrders>>
    headers: ReactNode
    // Useless on the page of a customer
    withCustomer?: boolean
}

export const OrdersTable = ({ orders, headers, withCustomer = true }: OrdersTableProps) => (
    <Table>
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
                    {withCustomer && (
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
