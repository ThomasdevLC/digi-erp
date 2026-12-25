import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { admin, answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const trace = { updatedBy: 'john@example.com', updatedAt: '2026-01-01T10:00:00Z' }
const mug = {
    id: 1,
    name: 'Tasse',
    weightGrams: 320,
    lengthMm: 100,
    widthMm: 90,
    heightMm: 80,
    volumeMm3: 720_000,
    points: 40,
    valueCents: 1290,
    ...trace,
}
const pageOf = (...content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})

const state = { pendingOrders: 0, ongoingOrders: 0, outOfStockItems: ['Livre', 'Sac'] }
const replies = {
    'GET /auth/me': { body: admin },
    'GET /articles': pageOf(mug),
    'GET /indicateurs/etat-actuel': { body: state },
}
const card = async (name: string) => within(await screen.findByRole('region', { name }))

test('creates an item, entering its value in euros and never its volume', async () => {
    const requests = mockApi({
        ...replies,
        'POST /articles': { status: 201, body: { ...mug, id: 2 } },
    })
    const user = userEvent.setup()
    renderApp('/catalogue')

    const row = await screen.findByRole('row', { name: /^Tasse/ })
    expect(row).toHaveTextContent('720')
    expect(row).toHaveTextContent('12,90 €')

    await user.click(screen.getByRole('button', { name: 'Ajouter un article' }))
    expect(screen.queryByLabelText(/Volume/)).not.toBeInTheDocument()
    await user.type(screen.getByLabelText('Nom'), 'Plateau')
    for (const [label, value] of [
        ['Poids (g)', '500'],
        ['Longueur (mm)', '400'],
        ['Largeur (mm)', '300'],
        ['Hauteur (mm)', '1,5'],
        ['Points', '0'],
        ['Valeur (€)', '19,999'],
    ]) {
        await user.type(screen.getByLabelText(label), value)
    }
    await user.click(screen.getByRole('button', { name: 'Valider' }))
    expect(await screen.findByText('Entrez un nombre entier')).toBeVisible()
    expect(screen.getByText(/Entrez un montant en euros/)).toBeVisible()

    await user.clear(screen.getByLabelText('Hauteur (mm)'))
    await user.type(screen.getByLabelText('Hauteur (mm)'), '8')
    await user.clear(screen.getByLabelText('Valeur (€)'))
    await user.type(screen.getByLabelText('Valeur (€)'), '19,99')
    await user.click(screen.getByRole('button', { name: 'Valider' }))

    await waitFor(() => expect(screen.queryByLabelText('Nom')).not.toBeInTheDocument())
    const sent = requests.find(({ method }) => method === 'POST')!
    expect(await sent.json()).toEqual({
        name: 'Plateau',
        weightGrams: 500,
        lengthMm: 400,
        widthMm: 300,
        heightMm: 8,
        points: 0,
        valueCents: 1999,
    })
})

test('shows why an update is refused', async () => {
    mockApi({
        ...replies,
        'PUT /articles/1': { status: 409, body: { message: 'L’article Tasse existe déjà' } },
    })
    const user = userEvent.setup()
    renderApp('/catalogue')

    await user.click(await screen.findByRole('button', { name: 'Modifier Tasse' }))
    expect(screen.getByLabelText('Valeur (€)')).toHaveValue('12,90')
    await user.click(screen.getByRole('button', { name: 'Valider' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('existe déjà')
})

test('calculates the averages on every page of the catalogue', async () => {
    // 101 items: the figures need two pages of 100
    const all = Array.from({ length: 101 }, (_, index) => ({
        ...mug,
        id: index + 1,
        name: `Article ${index}`,
        points: index === 100 ? 111 : 10,
        valueCents: index === 100 ? 11_100 : 1000,
    }))
    mockApi({
        ...replies,
        'GET /articles': ({ url }) => {
            const { searchParams } = new URL(url)
            const size = Number(searchParams.get('size'))
            const start = Number(searchParams.get('page')) * size
            return {
                body: {
                    content: all.slice(start, start + size),
                    totalElements: all.length,
                    totalPages: Math.ceil(all.length / size),
                },
            }
        },
    })
    renderApp('/catalogue')

    expect(await (await card('Articles du catalogue')).findByText('101')).toBeVisible()
    expect((await card('Valeur moyenne')).getByText(/^11,00\s€$/)).toBeVisible()
    expect((await card('Points moyens')).getByText('11')).toBeVisible()
    expect(await (await card('Articles en rupture')).findByText('2')).toBeVisible()
})

test('shows no average when the reading is incomplete', async () => {
    mockApi({
        ...replies,
        'GET /articles': { body: { content: [mug], totalElements: 2, totalPages: 1 } },
    })
    renderApp('/catalogue')

    expect(
        await (await card('Valeur moyenne')).findByRole('alert', {}, { timeout: 3000 }),
    ).toBeVisible()
    expect((await card('Points moyens')).queryByText('40')).not.toBeInTheDocument()
})

test('says that the catalogue is empty, without any average', async () => {
    mockApi({ ...replies, 'GET /articles': pageOf() })
    renderApp('/catalogue')

    expect(await screen.findByText('Aucun résultat.')).toBeVisible()
    expect(await (await card('Valeur moyenne')).findByText('Aucun article')).toBeVisible()
})

test('explains a failure of the API', async () => {
    mockApi({ ...replies, 'GET /articles': { status: 403, body: { message: 'Refus' } } })
    renderApp('/catalogue')

    expect(await (await card('Articles')).findByRole('alert')).toHaveTextContent('Refus')
})

test('shows the items as cards, a choice kept in the address with the search', async () => {
    const requests = mockApi({ ...replies, 'DELETE /articles/1': { status: 204 } })
    const user = userEvent.setup()
    const router = renderApp('/catalogue')
    await user.type(await screen.findByLabelText('Rechercher un article'), 'tas')
    await waitFor(() => expect(requests.some(({ url }) => url.includes('search=tas'))).toBe(true))

    await user.click(screen.getByRole('button', { name: 'Carte' }))

    const list = within(await screen.findByRole('list', { name: 'Articles' }))
    expect(router.state.location.search).toEqual({ vue: 'carte' })
    expect(screen.getByRole('button', { name: 'Carte' })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByLabelText('Rechercher un article')).toHaveValue('tas')
    expect(list.getByRole('heading', { name: 'Tasse' })).toBeVisible()
    expect(list.getByText('100 × 90 × 80')).toBeVisible()
    expect(screen.queryByRole('table')).not.toBeInTheDocument()

    await user.click(list.getByRole('button', { name: 'Supprimer Tasse' }))
    await answerDialog('Continuer')
    await waitFor(() =>
        expect(requests.filter(({ method }) => method === 'DELETE')).toHaveLength(1),
    )
})

test('opens on the view of the address', async () => {
    mockApi(replies)
    renderApp('/catalogue?vue=carte')
    expect(await screen.findByRole('list', { name: 'Articles' })).toBeVisible()
})

test.each(['/catalogue', '/conditionnement', '/roles'])(
    'refuses %s to the operators',
    async (path) => {
        for (const role of ['OP_COLIS', 'OP_STOCK']) {
            mockApi({ 'GET /auth/me': { body: { ...operator, roles: [role] } } })
            const router = renderApp(path)
            await waitFor(() => expect(router.state.location.pathname).toBe('/acces-refuse'))
        }
    },
)
