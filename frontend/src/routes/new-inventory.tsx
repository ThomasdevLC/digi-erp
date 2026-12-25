import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Field } from '@/components/Field'
import { InventoryCountRow } from '@/components/InventoryCountRow'
import { useConfirm } from '@/hooks/useConfirm'
import { useCreateInventory } from '@/hooks/useInventories'
import { useAllStocks } from '@/hooks/useStocks'
import { checkAccess } from '@/lib/access'
import { ApiError } from '@/lib/http-client'
import { MAX_COMMENT_LENGTH, parseQuantity } from '@/schemas/stock.schema'
import type { Stock } from '@/schemas/stock.schema'
import { useInventoryDraft, useInventoryDraftStore } from '@/store/inventory-draft.store'
import { Route as authenticatedRoute } from './authenticated'
import { Table } from '@/components/Table'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/inventaires/nouveau',
    beforeLoad: ({ context }) => checkAccess(context.user, '/inventaires'),
    component: NewInventoryPage,
})

function NewInventoryPage() {
    const stocks = useAllStocks()

    return (
        <>
            <Link to="/inventaires">Retour aux inventaires</Link>
            <h1>Saisir un inventaire</h1>
            <p>
                Un article laissé vide n’est pas compté : son stock ne change pas. Pour un article
                absent du rayon, saisissez 0.
            </p>
            {stocks.isPending && <p role="status">Chargement…</p>}
            {stocks.isError && (
                <ErrorAlert error={stocks.error} onRetry={() => void stocks.refetch()} />
            )}
            {stocks.data?.length === 0 && <p role="status">Aucun article enregistré.</p>}
            {stocks.data && stocks.data.length > 0 && <InventoryForm stocks={stocks.data} />}
        </>
    )
}

function InventoryForm({ stocks }: { stocks: Stock[] }) {
    const { user } = Route.useRouteContext()
    const navigate = Route.useNavigate()
    const { comment, counts } = useInventoryDraft(user.id)
    const { setComment, setCount, clear } = useInventoryDraftStore()
    const { mutate, reset, error, variables, isPending } = useCreateInventory()
    const { confirm, dialog } = useConfirm()
    const [filter, setFilter] = useState('')

    const counted = stocks.filter(({ itemId }) => counts[itemId])
    const isInvalid = counted.some(({ itemId }) => parseQuantity(counts[itemId].counted) === null)
    const isShown = ({ itemId, itemName }: Stock) =>
        itemName.toLowerCase().includes(filter.trim().toLowerCase()) ||
        // Rows to correct are never hidden
        (counts[itemId] && parseQuantity(counts[itemId].counted) === null) ||
        errorOf(itemId) !== undefined

    // The API names the lines by their position in the request
    function errorOf(itemId: number): string | undefined {
        const index = variables?.lines.findIndex((line) => line.itemId === itemId) ?? -1
        if (index < 0 || !(error instanceof ApiError)) return undefined
        return Object.entries(error.fieldErrors).find(([field]) =>
            field.startsWith(`lines[${index}].`),
        )?.[1]
    }

    const submit = async (event: SubmitEvent) => {
        event.preventDefault()
        if (isInvalid || counted.length === 0) return
        const message = `L’inventaire de ${counted.length} article(s) sera enregistré et ne sera plus modifiable.`
        if (!(await confirm({ message }))) return
        mutate(
            {
                comment,
                lines: counted.map(({ itemId }) => ({
                    itemId,
                    expectedQuantity: counts[itemId].expected,
                    countedQuantity: Number(counts[itemId].counted),
                })),
            },
            {
                onSuccess: ({ id }) =>
                    void navigate({
                        to: '/inventaires/$inventoryId',
                        params: { inventoryId: String(id) },
                    }),
            },
        )
    }

    const erase = async () => {
        const message = 'Toutes les quantités saisies et le commentaire seront effacés.'
        if (!(await confirm({ message, danger: true }))) return
        clear()
        reset()
    }

    return (
        <form onSubmit={(event) => void submit(event)} aria-label="Inventaire">
            {dialog}
            <Field
                label="Commentaire (facultatif)"
                maxLength={MAX_COMMENT_LENGTH}
                value={comment}
                onChange={(event) => setComment(user.id, event.target.value)}
            />
            <Field
                label="Filtrer les articles"
                type="search"
                value={filter}
                onChange={(event) => setFilter(event.target.value)}
                // Enter must not save the inventory
                onKeyDown={(event) => event.key === 'Enter' && event.preventDefault()}
            />
            <Table>
                <caption>Quantités comptées</caption>
                <thead>
                    <tr>
                        <th scope="col">Article</th>
                        <th scope="col">Quantité en stock</th>
                        <th scope="col">Quantité comptée</th>
                        <th scope="col">Écart</th>
                    </tr>
                </thead>
                <tbody>
                    {stocks.filter(isShown).map((stock) => (
                        <InventoryCountRow
                            key={stock.itemId}
                            stock={stock}
                            count={counts[stock.itemId]}
                            error={errorOf(stock.itemId)}
                            onChange={(count) => {
                                setCount(user.id, stock.itemId, count)
                                // The answer was about the previous counts
                                if (error) reset()
                            }}
                        />
                    ))}
                </tbody>
            </Table>
            <p role="status">{counted.length} article(s) compté(s)</p>
            {error && <ErrorAlert error={error} />}
            <button type="submit" disabled={isPending || isInvalid || counted.length === 0}>
                {isPending ? 'Enregistrement…' : 'Enregistrer l’inventaire'}
            </button>
            <button
                type="button"
                disabled={isPending || (counted.length === 0 && !comment)}
                onClick={() => void erase()}
            >
                Effacer la saisie
            </button>
        </form>
    )
}
