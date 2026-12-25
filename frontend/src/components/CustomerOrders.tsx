import { useState } from 'react'
import { useOrders } from '@/hooks/useOrders'
import { ErrorAlert } from './ErrorAlert'
import { OrdersTable } from './OrdersTable'
import { Pagination } from './Pagination'
import { Panel } from './Panel'

const COLUMNS = ['Numéro', 'Statut', 'Créée le', 'Points', 'Valeur', 'Suivi']

export function CustomerOrders({ customerId }: { customerId: number }) {
    const [page, setPage] = useState(1)
    const orders = useOrders({ customerId, page })

    return (
        <Panel title="Commandes" isFlush>
            {orders.isPending && <p role="status">Chargement des commandes…</p>}
            {orders.isError && (
                <ErrorAlert error={orders.error} onRetry={() => void orders.refetch()} />
            )}
            {orders.data?.content.length === 0 && <p>Aucune commande.</p>}
            {orders.data && orders.data.content.length > 0 && (
                <OrdersTable
                    orders={orders.data}
                    withCustomer={false}
                    headers={
                        <tr>
                            {COLUMNS.map((column) => (
                                <th key={column} scope="col">
                                    {column}
                                </th>
                            ))}
                        </tr>
                    }
                />
            )}
            {orders.data && (
                <Pagination page={page} totalPages={orders.data.totalPages} onChange={setPage} />
            )}
        </Panel>
    )
}
