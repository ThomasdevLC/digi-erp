import { createRoute, Link } from '@tanstack/react-router'
import { DownloadButton } from '@/components/DownloadButton'
import { ErrorAlert } from '@/components/ErrorAlert'
import { useInventory } from '@/hooks/useInventories'
import { checkAccess } from '@/lib/access'
import { formatDate, formatGap, formatNumber } from '@/lib/format'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/inventaires/$inventoryId',
    beforeLoad: ({ context }) => checkAccess(context.user, '/inventaires'),
    component: InventoryPage,
})

function InventoryPage() {
    const { inventoryId } = Route.useParams()
    const { data: inventory, isPending, error, refetch } = useInventory(inventoryId)

    return (
        <>
            <Link to="/inventaires">Retour aux inventaires</Link>
            {isPending && <p role="status">Chargement…</p>}
            {error && <ErrorAlert error={error} onRetry={() => void refetch()} />}
            {inventory && (
                <>
                    <h1>Inventaire {inventory.id}</h1>
                    <dl>
                        <dt>Date</dt>
                        <dd>{formatDate(inventory.createdAt)}</dd>
                        <dt>Auteur</dt>
                        <dd>{inventory.author}</dd>
                        <dt>Commentaire</dt>
                        <dd>{inventory.comment ?? 'Aucun'}</dd>
                    </dl>
                    <DownloadButton
                        path={`/documents/inventaires/${inventory.id}`}
                        label="Rapport (PDF)"
                    />
                    <Table>
                        <caption>Articles comptés</caption>
                        <thead>
                            <tr>
                                <th scope="col">Article</th>
                                <th scope="col">Quantité théorique</th>
                                <th scope="col">Quantité comptée</th>
                                <th scope="col">Écart</th>
                            </tr>
                        </thead>
                        <tbody>
                            {inventory.lines.map((line) => (
                                <tr key={line.itemName}>
                                    <td>{line.itemName}</td>
                                    <td>{formatNumber(line.expectedQuantity)}</td>
                                    <td>{formatNumber(line.countedQuantity)}</td>
                                    <td>{formatGap(line.gap)}</td>
                                </tr>
                            ))}
                        </tbody>
                    </Table>
                </>
            )}
        </>
    )
}
