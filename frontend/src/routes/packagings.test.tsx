import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { admin, answerDialog, mockApi, renderApp } from '@/test/render-app'

const packaging = (id: number, name: string) => ({
    id,
    name,
    lengthMm: 300,
    widthMm: 200,
    heightMm: 100,
    volumeMm3: 6_000_000,
    weightGrams: 150,
    updatedBy: 'john@example.com',
    updatedAt: '2026-01-01T10:00:00Z',
})
const pageOf = (...content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})
const statistics = (months: number[], packagings: [string | null, number][]) => ({
    body: {
        months: months.map((shippedOrders, index) => ({
            month: `2026-0${index + 1}`,
            createdOrders: 0,
            shippedOrders,
        })),
        packagings: packagings.map(([packagingName, parcels]) => ({ packagingName, parcels })),
        totalWeightGrams: 0,
        shippingCents: 0,
    },
})
const rate = {
    code: 'PACKAGING_FILL_RATE',
    label: 'Taux',
    value: 85,
    min: 1,
    max: 100,
    updatedBy: 'john@example.com',
    updatedAt: '2026-01-01T10:00:00Z',
}
const replies = {
    'GET /auth/me': { body: admin },
    'GET /emballages': pageOf(packaging(1, 'Carton'), packaging(2, 'Caisse')),
    'GET /parametres': { body: [rate] },
    'GET /statistiques/colis': ({ url }: Request) =>
        url.includes('start=2025-03-02')
            ? statistics(
                  [12],
                  [
                      [null, 9],
                      ['Carton', 8],
                  ],
              )
            : statistics([2, 3], []),
}
const card = async (name: string) => within(await screen.findByRole('region', { name }))

// A Sunday, the first day of a month: its week starts in the previous one
beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-03-01T10:00:00Z') })
})
afterEach(() => {
    vi.useRealTimers()
})

test('shows the figures and the uses over the written periods', async () => {
    const requests = mockApi(replies)
    renderApp('/conditionnement')

    expect(await (await card('Total emballages')).findByText('2')).toBeVisible()
    const mostUsed = await card('Le plus utilisé')
    expect(await mostUsed.findByText('Carton')).toBeVisible()
    expect(mostUsed.getByText('8 colis en 12 mois')).toBeVisible()
    const week = await card('Colis cette semaine')
    expect(await week.findByText('5')).toBeVisible()
    expect(week.getByText('Expédiés depuis le lundi 23/02/2026')).toBeVisible()
    expect(await (await card('Remplissage maximum')).findByText('85 %')).toBeVisible()

    const list = await card('Emballages')
    expect(list.getByText(/du 02\/03\/2025 au 01\/03\/2026\. 9 colis sans emballage/)).toBeVisible()
    expect(list.getByRole('row', { name: /^Carton .* 8 colis/ })).toBeVisible()
    expect(list.getByRole('row', { name: /^Caisse .* 0 colis/ })).toBeVisible()
    const periods = requests
        .filter(({ url }) => url.includes('/statistiques/'))
        .map(({ url }) => new URL(url).search)
    expect(periods.sort()).toEqual([
        '?start=2025-03-02&end=2026-03-01',
        '?start=2026-02-23&end=2026-03-01',
    ])
})

test('says when no packaging is used, or when several are the most used', async () => {
    let uses: [string, number][] = []
    mockApi({ ...replies, 'GET /statistiques/colis': () => statistics([0], uses) })
    const router = renderApp('/conditionnement')
    expect(await (await card('Le plus utilisé')).findByText('Aucun')).toBeVisible()

    uses = [
        ['Caisse', 4],
        ['Carton', 4],
    ]
    await router.navigate({ to: '/acces-refuse' })
    await router.navigate({ to: '/conditionnement' })
    expect(
        await (
            await card('Le plus utilisé')
        ).findByText('4 colis en 12 mois, à égalité avec 1 autre(s)'),
    ).toBeVisible()
})

test('keeps the list when the uses cannot be read', async () => {
    mockApi({ ...replies, 'GET /statistiques/colis': { status: 403, body: { message: 'Refus' } } })
    renderApp('/conditionnement')

    expect(await screen.findByRole('row', { name: /^Carton .* Indisponible/ })).toBeVisible()
    expect(await (await card('Le plus utilisé')).findByRole('alert')).toHaveTextContent('Refus')
})

test('says that there is no packaging, or why the list is missing', async () => {
    let empty = true
    mockApi({
        ...replies,
        'GET /emballages': () =>
            empty ? pageOf() : { status: 403, body: { message: 'Liste refusée' } },
    })
    const router = renderApp('/conditionnement')
    expect(await screen.findByText('Aucun résultat.')).toBeVisible()

    empty = false
    await router.navigate({ to: '/conditionnement', reloadDocument: false })
    await userEvent.type(screen.getByLabelText('Rechercher un emballage'), 'x')
    expect(await (await card('Emballages')).findByRole('alert')).toHaveTextContent('Liste refusée')
})

test('creates and updates a packaging in a dialog, keeping it open after a refusal', async () => {
    let refused = true
    const requests = mockApi({
        ...replies,
        'POST /emballages': () =>
            refused
                ? { status: 409, body: { message: 'L’emballage Boîte existe déjà' } }
                : { status: 201, body: packaging(3, 'Boîte') },
        'PUT /emballages/1': { body: packaging(1, 'Carton fort') },
    })
    const user = userEvent.setup()
    renderApp('/conditionnement')

    await user.click(await screen.findByRole('button', { name: 'Ajouter un emballage' }))
    const dialog = within(screen.getByRole('dialog', { name: 'Ajouter un emballage' }))
    expect(dialog.getByLabelText('Nom')).toHaveFocus()
    for (const [label, value] of [
        ['Nom', 'Boîte'],
        ['Longueur intérieure (mm)', '100'],
        ['Largeur intérieure (mm)', '80'],
        ['Hauteur intérieure (mm)', '60'],
        ['Poids à vide (g)', '40'],
    ]) {
        await user.type(dialog.getByLabelText(label), value)
    }
    await user.click(dialog.getByRole('button', { name: 'Valider' }))
    expect(await dialog.findByRole('alert')).toHaveTextContent('existe déjà')

    refused = false
    await user.click(dialog.getByRole('button', { name: 'Valider' }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(await requests.filter(({ method }) => method === 'POST')[1].json()).toEqual({
        name: 'Boîte',
        lengthMm: 100,
        widthMm: 80,
        heightMm: 60,
        weightGrams: 40,
    })

    await user.click(screen.getByRole('button', { name: 'Modifier Carton' }))
    await user.type(screen.getByLabelText('Nom'), ' fort')
    await user.click(screen.getByRole('button', { name: 'Valider' }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    const update = requests.find(({ method }) => method === 'PUT')!
    expect(await update.json()).toMatchObject({ name: 'Carton fort', lengthMm: 300 })
})

test('shows why a used packaging is not deleted', async () => {
    const message = 'Des commandes l’utilisent'
    mockApi({ ...replies, 'DELETE /emballages/1': { status: 409, body: { message } } })
    renderApp('/conditionnement')

    await userEvent.click(await screen.findByRole('button', { name: 'Supprimer Carton' }))
    await answerDialog('Continuer')

    expect(await screen.findByRole('alert')).toHaveTextContent(message)
    expect(screen.getByRole('button', { name: 'Supprimer Carton' })).toBeVisible()
})
