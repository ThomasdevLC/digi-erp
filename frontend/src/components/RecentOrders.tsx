import { Link } from '@tanstack/react-router'
import { useOrders } from '@/hooks/useOrders'
import { formatDate } from '@/lib/format'
import { Avatar } from './Avatar'
import { ErrorAlert } from './ErrorAlert'
import { StatusBadge } from './StatusBadge'
import { Table } from './Table'
import styles from './Dashboard.module.css'

const MAX_ORDERS = 5

export function RecentOrders() {
    // The latest orders come first by default
    const { data, error, refetch } = useOrders({})

    return (
        <section className="panel" aria-labelledby="recent-orders-title">
            <header className={styles.header}>
                <h2 id="recent-orders-title">Commandes récentes</h2>
                <Link to="/commandes">Voir toutes les commandes</Link>
            </header>
            {error ? (
                <div className={styles.body}>
                    <ErrorAlert error={error} onRetry={() => void refetch()} />
                </div>
            ) : !data ? (
                <p role="status" className={styles.body}>
                    Chargement…
                </p>
            ) : data.content.length === 0 ? (
                <p className={styles.body}>Aucune commande.</p>
            ) : (
                <Table aria-labelledby="recent-orders-title">
                    <thead className="visually-hidden">
                        <tr>
                            <th scope="col">Numéro</th>
                            <th scope="col">Client</th>
                            <th scope="col">Créée le</th>
                            <th scope="col">Statut</th>
                        </tr>
                    </thead>
                    <tbody>
                        {data.content.slice(0, MAX_ORDERS).map((order) => {
                            const customer = `${order.customerFirstname} ${order.customerLastname}`
                            return (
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
                                    <td className={styles.person}>
                                        <Avatar name={customer} />
                                        {customer}
                                    </td>
                                    <td>{formatDate(order.createdAt)}</td>
                                    <td>
                                        <StatusBadge status={order.status} />
                                    </td>
                                </tr>
                            )
                        })}
                    </tbody>
                </Table>
            )}
        </section>
    )
}
