import { createRoute, Link } from '@tanstack/react-router'
import { DownloadButton } from '@/components/DownloadButton'
import { PagedList } from '@/components/PagedList'
import { useInventories } from '@/hooks/useInventories'
import { checkAccess } from '@/lib/access'
import { formatDate, formatNumber } from '@/lib/format'
import { inventorySearchSchema } from '@/schemas/inventory.schema'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

const COLUMNS = ['Numéro', 'Date', 'Auteur', 'Commentaire', 'Articles comptés', 'Écarts']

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
            <PagedList
                query={inventories}
                page={page}
                empty="Aucun inventaire enregistré."
                onPageChange={(newPage) => void navigate({ search: { page: newPage } })}
            >
                {(data) => (
                    <Table
                        caption={`${formatNumber(data.totalElements)} inventaire(s), du plus récent au plus ancien`}
                        columns={COLUMNS}
                    >
                        <tbody>
                            {data.content.map((inventory) => (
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
            </PagedList>
        </>
    )
}
