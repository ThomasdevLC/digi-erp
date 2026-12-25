import { createRoute, Link } from '@tanstack/react-router'
import { DownloadButton } from '@/components/DownloadButton'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Pagination } from '@/components/Pagination'
import { useInventories } from '@/hooks/useInventories'
import { checkAccess } from '@/lib/access'
import { formatDate, formatNumber } from '@/lib/format'
import { inventorySearchSchema } from '@/schemas/inventory.schema'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/inventaires',
    validateSearch: inventorySearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/inventaires'),
    component: InventoriesPage,
})

function InventoriesPage() {
    const { page = 1 } = Route.useSearch()
    const navigate = Route.useNavigate()
    const inventories = useInventories(page)

    return (
        <>
            <h1>Inventaires</h1>
            <Link to="/inventaires/nouveau" className="button button-accent">
                Saisir un inventaire
            </Link>
            <div className="actions">
                <DownloadButton
                    path="/documents/feuille-de-comptage.pdf"
                    label="Feuille de comptage (PDF)"
                />
            </div>
            {inventories.isPending && <p role="status">Chargement…</p>}
            {inventories.isError && (
                <ErrorAlert error={inventories.error} onRetry={() => void inventories.refetch()} />
            )}
            {inventories.data?.content.length === 0 && (
                <p role="status">Aucun inventaire enregistré.</p>
            )}
            {inventories.data && inventories.data.content.length > 0 && (
                <Table>
                    <caption>
                        {formatNumber(inventories.data.totalElements)} inventaire(s), du plus récent
                        au plus ancien
                    </caption>
                    <thead>
                        <tr>
                            <th scope="col">Numéro</th>
                            <th scope="col">Date</th>
                            <th scope="col">Auteur</th>
                            <th scope="col">Commentaire</th>
                            <th scope="col">Articles comptés</th>
                            <th scope="col">Écarts</th>
                        </tr>
                    </thead>
                    <tbody>
                        {inventories.data.content.map((inventory) => (
                            <tr key={inventory.id}>
                                <td>
                                    <Link
                                        to="/inventaires/$inventoryId"
                                        params={{ inventoryId: String(inventory.id) }}
                                        aria-label={`Ouvrir l’inventaire ${inventory.id}`}
                                    >
                                        {inventory.id}
                                    </Link>
                                </td>
                                <td>{formatDate(inventory.createdAt)}</td>
                                <td>{inventory.author}</td>
                                <td>{inventory.comment}</td>
                                <td>{formatNumber(inventory.itemCount)}</td>
                                <td>{formatNumber(inventory.gapCount)}</td>
                            </tr>
                        ))}
                    </tbody>
                </Table>
            )}
            {inventories.data && (
                <Pagination
                    page={page}
                    totalPages={inventories.data.totalPages}
                    onChange={(newPage) => void navigate({ search: { page: newPage } })}
                />
            )}
        </>
    )
}
