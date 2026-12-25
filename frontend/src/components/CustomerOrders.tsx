import { useState } from 'react'
import { useOrders } from '@/hooks/useOrders'
import { OrdersTable } from './OrdersTable'
import { PagedList } from './PagedList'
import { Panel } from './Panel'

export function CustomerOrders({ customerId }: { customerId: number }) {
    const [page, setPage] = useState(1)
    const orders = useOrders({ customerId, page })

    return (
        <Panel title="Commandes" isFlush>
            <PagedList query={orders} page={page} empty="Aucune commande." onPageChange={setPage}>
                {(data) => <OrdersTable orders={data} />}
            </PagedList>
        </Panel>
    )
}
