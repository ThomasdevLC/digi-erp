import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import { useAuthStore } from '@/store/auth.store'
import { useInventoryDraftStore } from '@/store/inventory-draft.store'
import { answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const stock = (id: number, itemName: string, quantity: number) => ({
    id,
    itemId: id + 100,
    itemName,
    quantity,
    points: 1,
    valueCents: 100,
    weightGrams: 1,
    lengthMm: 1,
    widthMm: 1,
    heightMm: 1,
    volumeMm3: 1,
})
const page = (content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})
const stockOperator = { ...operator, id: 3, roles: ['OP_STOCK'] }
const profile = { 'GET /auth/me': { body: stockOperator } }
const inventory = {
    id: 7,
    createdAt: '2026-01-10T10:00:00Z',
    author: 'mike@example.com',
    comment: null,
    lines: [
        { itemId: 101, itemName: 'Tasse', expectedQuantity: 12, countedQuantity: 13, gap: 1 },
        { itemId: null, itemName: 'Ancien', expectedQuantity: 5, countedQuantity: 0, gap: -5 },
    ],
}
const posts = (requests: Request[]) => requests.filter(({ method }) => method === 'POST')

beforeEach(() => {
    useInventoryDraftStore.getState().clear()
})

describe('new inventory', () => {
    it('sends the counted items only, a zero included', async () => {
        const requests = mockApi({
            ...profile,
            'GET /stocks': page([
                stock(1, 'Tasse', 12),
                stock(2, 'Plateau', 5),
                stock(3, 'Sac', 9),
            ]),
            'POST /inventaires': { status: 201, body: inventory },
            'GET /inventaires/7': { body: inventory },
        })
        const router = renderApp('/inventaires/nouveau')

        await userEvent.type(await screen.findByLabelText('Quantité comptée de Tasse'), '13')
        await userEvent.type(screen.getByLabelText('Quantité comptée de Plateau'), '0')
        await userEvent.type(screen.getByLabelText('Quantité comptée de Sac'), '4')
        await userEvent.clear(screen.getByLabelText('Quantité comptée de Sac'))
        // Items hidden by the filter are still sent
        await userEvent.type(screen.getByLabelText('Filtrer les articles'), 'tas{Enter}')
        expect(screen.queryByLabelText('Quantité comptée de Plateau')).not.toBeInTheDocument()
        expect(posts(requests)).toHaveLength(0)
        await userEvent.click(screen.getByRole('button', { name: 'Enregistrer l’inventaire' }))
        await answerDialog('Revenir')
        expect(posts(requests)).toHaveLength(0)
        await userEvent.click(screen.getByRole('button', { name: 'Enregistrer l’inventaire' }))
        await answerDialog('Continuer')

        await waitFor(() => expect(router.state.location.pathname).toBe('/inventaires/7'))
        expect(posts(requests)).toHaveLength(1)
        expect(await posts(requests)[0].json()).toEqual({
            comment: '',
            lines: [
                { itemId: 101, expectedQuantity: 12, countedQuantity: 13 },
                { itemId: 102, expectedQuantity: 5, countedQuantity: 0 },
            ],
        })
        expect(await screen.findByRole('row', { name: 'Tasse 12 13 +1' })).toBeVisible()
        expect(screen.getByRole('row', { name: 'Ancien 5 0 -5' })).toBeVisible()
        expect(useInventoryDraftStore.getState().counts).toEqual({})
    })

    it('keeps the typing after a conflict and asks to check the changed item', async () => {
        let quantity = 12
        let refuse = true
        const requests = mockApi({
            ...profile,
            'GET /stocks': () => page([stock(1, 'Tasse', quantity), stock(2, 'Plateau', 5)]),
            'POST /inventaires': () => {
                quantity = 10
                return refuse
                    ? {
                          status: 409,
                          body: {
                              message: 'Le stock a changé entre-temps',
                              fieldErrors: {
                                  'lines[0].expectedQuantity': 'Quantité actuelle : 10',
                              },
                          },
                      }
                    : { status: 201, body: inventory }
            },
            'GET /inventaires/7': { body: inventory },
        })
        renderApp('/inventaires/nouveau')
        await userEvent.type(await screen.findByLabelText('Quantité comptée de Tasse'), '9')
        await userEvent.type(screen.getByLabelText('Quantité comptée de Plateau'), '5')
        await userEvent.click(screen.getByRole('button', { name: 'Enregistrer l’inventaire' }))
        await answerDialog('Continuer')

        expect(await screen.findByRole('alert')).toHaveTextContent('Le stock a changé entre-temps')
        expect(await screen.findByText(/Le stock est passé de 12 à 10/)).toBeVisible()
        expect(screen.getByLabelText('Quantité comptée de Tasse')).toHaveValue('9')
        expect(screen.getByLabelText('Quantité comptée de Plateau')).toHaveValue('5')

        refuse = false
        await userEvent.click(
            screen.getByRole('button', { name: 'Garder la quantité comptée de Tasse' }),
        )
        expect(screen.queryByRole('alert')).not.toBeInTheDocument()
        await userEvent.click(screen.getByRole('button', { name: 'Enregistrer l’inventaire' }))
        await answerDialog('Continuer')

        await screen.findByRole('heading', { name: 'Inventaire 7' })
        expect(await posts(requests)[1].json()).toMatchObject({
            lines: [
                { itemId: 101, expectedQuantity: 10, countedQuantity: 9 },
                { itemId: 102, expectedQuantity: 5, countedQuantity: 5 },
            ],
        })
    })

    it('blocks an invalid quantity', async () => {
        mockApi({ ...profile, 'GET /stocks': page([stock(1, 'Tasse', 12)]) })
        renderApp('/inventaires/nouveau')

        const input = await screen.findByLabelText('Quantité comptée de Tasse')
        for (const invalid of ['1,5', '-1', 'abc', '1000001']) {
            await userEvent.clear(input)
            await userEvent.type(input, invalid)
            expect(input).toHaveAccessibleDescription('Nombre entier de 0 à 1 000 000')
            expect(screen.getByRole('button', { name: 'Enregistrer l’inventaire' })).toBeDisabled()
        }
    })

    it('erases the typing only after a confirmation', async () => {
        mockApi({ ...profile, 'GET /stocks': page([stock(1, 'Tasse', 12)]) })
        renderApp('/inventaires/nouveau')
        const input = await screen.findByLabelText('Quantité comptée de Tasse')
        await userEvent.type(input, '9')
        const button = screen.getByRole('button', { name: 'Effacer la saisie' })

        await userEvent.click(button)
        await answerDialog('Revenir')
        expect(input).toHaveValue('9')

        await userEvent.click(button)
        await answerDialog('Continuer')
        await waitFor(() => expect(input).toHaveValue(''))
    })

    it('keeps the typing when the session ends, for its owner only', async () => {
        let user = stockOperator
        mockApi({
            'GET /auth/me': () => ({ body: user }),
            'GET /stocks': page([stock(1, 'Tasse', 12)]),
            'POST /inventaires': { status: 401, body: { message: 'Session expirée' } },
        })
        const router = renderApp('/inventaires/nouveau')
        await userEvent.type(await screen.findByLabelText('Quantité comptée de Tasse'), '9')
        await userEvent.click(screen.getByRole('button', { name: 'Enregistrer l’inventaire' }))
        await answerDialog('Continuer')
        expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeVisible()

        useAuthStore.getState().openSession('jwt2')
        await router.navigate({ to: '/inventaires/nouveau' })
        expect(await screen.findByLabelText('Quantité comptée de Tasse')).toHaveValue('9')

        user = { ...stockOperator, id: 4 }
        useAuthStore.getState().closeSession()
        await screen.findByRole('heading', { name: 'Connexion' })
        useAuthStore.getState().openSession('jwt3')
        await router.navigate({ to: '/inventaires/nouveau' })
        expect(await screen.findByLabelText('Quantité comptée de Tasse')).toHaveValue('')
    })
})

describe('inventories', () => {
    it('lists the inventories', async () => {
        mockApi({
            ...profile,
            'GET /inventaires': page([
                { ...inventory, lines: undefined, itemCount: 12, gapCount: 3 },
            ]),
        })
        renderApp('/inventaires')

        const row = within(await screen.findByRole('row', { name: /mike@example.com/ }))
        expect(row.getByRole('link', { name: 'Ouvrir l’inventaire 7' })).toBeVisible()
        expect(row.getByRole('cell', { name: '12' })).toBeVisible()
        expect(row.getByRole('cell', { name: '3' })).toBeVisible()
    })

    it('shows why a document could not be created', async () => {
        const message = 'Aucun article n’est enregistré'
        const requests = mockApi({
            ...profile,
            'GET /inventaires': page([]),
            'GET /documents/feuille-de-comptage.pdf': { status: 422, body: { message } },
        })
        renderApp('/inventaires')

        await userEvent.click(
            await screen.findByRole('button', { name: 'Feuille de comptage (PDF)' }),
        )

        expect(await screen.findByRole('alert')).toHaveTextContent(message)
        expect(requests.at(-1)?.headers.get('Authorization')).toBe('Bearer jwt')
        expect(requests.at(-1)?.url).not.toContain('jwt')
    })
})

describe('stock correction', () => {
    const movement = {
        id: 1,
        action: 'UPDATED',
        author: 'mike@example.com',
        createdAt: '2026-01-10T10:00:00Z',
        detail: 'Sortie de 2 pour la commande 1 : 14 → 12',
    }

    it('keeps the typing when the stock has changed, then sends the quantity seen', async () => {
        let quantity = 12
        let refuse = true
        const requests = mockApi({
            ...profile,
            'GET /stocks/1': () => ({ body: stock(1, 'Tasse', quantity) }),
            'GET /stocks/1/mouvements': page([movement]),
            'PUT /stocks/1/quantite': () => {
                quantity = refuse ? 10 : 9
                return refuse
                    ? { status: 409, body: { message: 'Quantité actuelle : 10' } }
                    : { body: stock(1, 'Tasse', quantity) }
            },
        })
        renderApp('/stocks/1')
        expect(await screen.findByText(movement.detail)).toBeVisible()
        await userEvent.type(screen.getByLabelText('Nouvelle quantité'), '9')
        await userEvent.selectOptions(screen.getByLabelText('Motif'), 'Casse ou perte')
        await userEvent.click(screen.getByRole('button', { name: 'Corriger le stock' }))
        expect(await screen.findByText(/Le stock est passé de 12 à 10/)).toBeVisible()
        expect(screen.getByLabelText('Nouvelle quantité')).toHaveValue('9')

        refuse = false
        await userEvent.click(screen.getByRole('button', { name: 'Garder ma quantité' }))
        await userEvent.click(screen.getByRole('button', { name: 'Corriger le stock' }))

        expect(await screen.findByText('Stock corrigé.')).toBeVisible()
        const sent = requests.filter(({ method }) => method === 'PUT')
        expect(await sent[0].json()).toMatchObject({ expectedQuantity: 12, quantity: 9 })
        expect(await sent[1].json()).toMatchObject({ expectedQuantity: 10, reason: 'LOSS' })
    })

    it('is hidden from parcel operators', async () => {
        mockApi({
            'GET /auth/me': { body: operator },
            'GET /stocks': page([stock(1, 'Tasse', 12)]),
        })
        const router = renderApp('/stocks')
        expect(await screen.findByRole('cell', { name: 'Tasse' })).toBeVisible()
        expect(screen.queryByRole('link', { name: 'Tasse' })).not.toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /PDF/ })).not.toBeInTheDocument()

        await router.navigate({ to: '/stocks/$stockId', params: { stockId: '1' } })
        expect(router.state.location.pathname).toBe('/acces-refuse')
    })
})
