import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const date = '2026-01-01T10:00:00Z'
const address = {
    streetNumber: '1',
    streetName: 'rue A',
    addition1: null,
    addition2: null,
    addition3: null,
    townName: 'Bourg',
    postalCode: '01000',
}
const customer = {
    id: 4,
    civility: null,
    lastname: 'Durand',
    firstname: 'Alix',
    email: null,
    phone: null,
    addresses: [
        { ...address, id: 9, townId: 7 },
        { ...address, id: 10, streetName: 'rue B', townId: 7 },
    ],
    updatedBy: 'anna@example.com',
    updatedAt: date,
}
const stock = {
    id: 1,
    itemId: 21,
    itemName: 'Tasse',
    quantity: 5,
    points: 40,
    valueCents: 1290,
    weightGrams: 320,
    lengthMm: 110,
    widthMm: 90,
    heightMm: 95,
    volumeMm3: 940_500,
}
const order = {
    id: 12,
    customerId: 4,
    customerLastname: 'Durand',
    customerFirstname: 'Alix',
    status: 'PENDING',
    comment: null,
    deliveryAddress: { ...address, streetName: 'ancienne rue' },
    lines: [
        {
            itemId: 21,
            itemName: 'Tasse',
            quantity: 2,
            points: 40,
            valueCents: 1290,
            totalPoints: 80,
            totalValueCents: 2580,
            availableQuantity: 5,
        },
    ],
    totalPoints: 80,
    totalValueCents: 2580,
    parcel: null,
    trackingNumber: null,
    createdAt: date,
    processedAt: null,
    shippedAt: null,
    updatedBy: 'anna@example.com',
    updatedAt: date,
}
const ongoing = { ...order, status: 'ONGOING', processedAt: date }
const pageOf = (...content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})
const replies = {
    'GET /auth/me': { body: operator },
    'GET /clients/4': { body: customer },
    'GET /clients/4/historique': { body: [] },
    'GET /stocks': pageOf(stock),
    'GET /commandes': pageOf(order),
    'GET /commandes/12': { body: order },
    'GET /commandes/12/historique': { body: [] },
}

test('creates an order from the page of a customer, showing totals and shortages', async () => {
    let refused = false
    const requests = mockApi({
        ...replies,
        'POST /commandes': () => {
            if (refused) return { status: 201, body: order }
            refused = true
            const message = 'Stock insuffisant : Tasse (demandé 6, disponible 5)'
            const fieldErrors = { 'lines[0].quantity': 'Stock insuffisant : demandé 6' }
            return { status: 422, body: { message, fieldErrors } }
        },
    })
    const user = userEvent.setup()
    const router = renderApp('/clients/4')

    await user.click(await screen.findByRole('link', { name: 'Créer une commande' }))
    await user.click(await screen.findByRole('button', { name: 'Enregistrer' }))
    expect(await screen.findByText('Choisissez une adresse', { selector: '.error' })).toBeVisible()
    expect(screen.getByText('Ajoutez au moins un article')).toBeVisible()

    await user.selectOptions(screen.getByLabelText('Adresse de livraison'), '10')
    expect(screen.getByText(/^Aucun article pour l’instant/)).toBeVisible()
    await user.click(screen.getByLabelText('Ajouter un article'))
    await user.click(await screen.findByRole('option', { name: 'Tasse 5 en stock · 40 points' }))
    const quantity = screen.getByLabelText('Quantité de Tasse')
    expect(quantity).toHaveFocus()
    await user.clear(quantity)
    await user.type(quantity, '6')
    expect(screen.getByText('240 points, 77,40 €')).toBeVisible()

    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('disponible 5')
    expect(quantity).toHaveAccessibleDescription(/demandé 6/)

    await user.clear(quantity)
    await user.type(quantity, '2')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))
    expect(await screen.findByRole('heading', { name: 'Commande 12' })).toBeVisible()
    expect(router.state.location.pathname).toBe('/commandes/12')
    expect(await requests.filter(({ method }) => method === 'POST')[1].json()).toEqual({
        customerId: 4,
        addressId: 10,
        comment: '',
        lines: [{ itemId: 21, quantity: 2 }],
    })
})

const sold = { ...stock, id: 2, itemId: 22, itemName: 'Livre', quantity: 0 }

test('finds an item with the keyboard, without saving the order', async () => {
    const requests = mockApi({
        ...replies,
        'GET /stocks': ({ url }) =>
            url.includes('name=') ? pageOf(stock) : pageOf(sold, stock, { ...stock, id: 3 }),
    })
    const user = userEvent.setup()
    renderApp('/commandes/nouvelle?client=4')
    const field = await screen.findByRole('combobox', { name: 'Ajouter un article' })
    expect(field).toHaveAttribute('aria-expanded', 'false')

    // Opened without any text, an item out of stock is announced and cannot be chosen
    act(() => field.focus())
    await user.keyboard('{ArrowDown}')
    const soldOut = await screen.findByRole('option', { name: 'Livre Rupture' })
    expect(field).toHaveAttribute('aria-expanded', 'true')
    expect(soldOut).toHaveAttribute('aria-disabled', 'true')
    await user.keyboard('{ArrowDown}')
    expect(field).toHaveAttribute('aria-activedescendant', soldOut.id)
    await user.keyboard('{Enter}')
    expect(screen.queryByLabelText('Quantité de Livre')).not.toBeInTheDocument()

    await user.keyboard('{Escape}')
    expect(field).toHaveAttribute('aria-expanded', 'false')
    expect(field).toHaveFocus()

    // Enter does nothing until the results of the typed text are there
    await user.keyboard('tas{Enter}')
    expect(screen.queryByLabelText('Quantité de Tasse')).not.toBeInTheDocument()
    expect(await screen.findByText('1 résultat(s)')).toBeVisible()
    await user.keyboard('{Enter}')
    expect(await screen.findByLabelText('Quantité de Tasse')).toHaveFocus()
    expect(field).toHaveValue('')

    await user.click(field)
    await waitFor(() =>
        expect(screen.getAllByRole('option', { name: 'Tasse Déjà ajouté' })[0]).toHaveAttribute(
            'aria-disabled',
            'true',
        ),
    )
    expect(requests.some(({ method }) => method === 'POST')).toBe(false)

    // Another customer means another order
    await user.click(screen.getByRole('button', { name: 'Changer de client' }))
    await answerDialog('Continuer')
    expect(await screen.findByRole('combobox', { name: 'Client' })).toBeVisible()
})

test.each([
    ['PENDING', 'Calculer le conditionnement'],
    ['ONGOING', 'Expédier la commande'],
    ['DONE', undefined],
])('offers the only next step of an order %s', async (status, step) => {
    mockApi({ ...replies, 'GET /commandes/12': { body: { ...order, status } } })
    renderApp('/commandes/12')

    await screen.findByRole('heading', { name: 'Commande 12' })
    const steps = ['Calculer le conditionnement', 'Expédier la commande'].filter((name) =>
        screen.queryByRole('button', { name }),
    )
    expect(steps).toEqual(step ? [step] : [])
})

test('updates a pending order while keeping its copied address', async () => {
    const requests = mockApi({ ...replies, 'PUT /commandes/12': { body: order } })
    const user = userEvent.setup()
    renderApp('/commandes/12')

    expect(await screen.findByText('En attente')).toBeVisible()
    expect(screen.queryByRole('button', { name: /Expédier/ })).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Modifier' }))
    expect(await screen.findByRole('option', { name: /Garder : 1 ancienne rue/ })).toBeVisible()
    await user.type(screen.getByLabelText('Commentaire (facultatif)'), 'Fragile')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findByRole('button', { name: 'Modifier' })).toBeVisible()
    expect(await requests.find(({ method }) => method === 'PUT')!.json()).toEqual({
        addressId: null,
        comment: 'Fragile',
        lines: [{ itemId: 21, quantity: 2 }],
    })
})

test('ships an order being prepared after a confirmation', async () => {
    let current: unknown = ongoing
    const requests = mockApi({
        ...replies,
        'GET /commandes/12': () => ({ body: current }),
        'POST /commandes/12/expedition': () => {
            current = { ...ongoing, status: 'DONE', shippedAt: date, trackingNumber: 'AB1' }
            return { body: current }
        },
    })
    const user = userEvent.setup()
    renderApp('/commandes/12')

    const button = await screen.findByRole('button', { name: 'Expédier la commande' })
    expect(screen.queryByRole('button', { name: 'Modifier' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Calculer/ })).not.toBeInTheDocument()
    await user.click(button)
    await user.click(screen.getByRole('button', { name: 'Annuler' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(requests.some(({ method }) => method === 'POST')).toBe(false)

    await user.click(button)
    const dialog = within(screen.getByRole('dialog'))
    await user.type(dialog.getByLabelText('Numéro de suivi (facultatif)'), 'AB1')
    await user.click(dialog.getByRole('button', { name: 'Confirmer l’expédition' }))
    expect(await screen.findByText('Expédiée')).toBeVisible()
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(button).not.toBeInTheDocument()
    expect(screen.getByLabelText('Numéro de suivi (facultatif)')).toHaveValue('AB1')
    expect(requests.filter(({ method }) => method === 'POST')).toHaveLength(1)
    expect(await requests.find(({ method }) => method === 'POST')!.json()).toEqual({
        trackingNumber: 'AB1',
    })
})

test('shows the refusal and the new status when somebody else shipped the order', async () => {
    let current: unknown = ongoing
    mockApi({
        ...replies,
        'GET /commandes/12': () => ({ body: current }),
        'POST /commandes/12/expedition': () => {
            current = { ...ongoing, status: 'DONE', shippedAt: date }
            return { status: 409, body: { message: 'Commande déjà expédiée' } }
        },
    })
    const user = userEvent.setup()
    renderApp('/commandes/12')

    await user.click(await screen.findByRole('button', { name: 'Expédier la commande' }))
    await user.click(screen.getByRole('button', { name: 'Confirmer l’expédition' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Commande déjà expédiée')
    expect(await screen.findByText('Expédiée')).toBeVisible()
})

test('filters orders by status and searches a number', async () => {
    const requests = mockApi(replies)
    const user = userEvent.setup()
    renderApp('/commandes')

    const row = await screen.findByRole('row', { name: /Alix Durand/ })
    expect(row).toHaveTextContent('En attente')
    await user.selectOptions(screen.getByLabelText('Statut'), 'En préparation')
    await user.type(screen.getByLabelText(/Rechercher par numéro/), '12')

    await waitFor(() => {
        const { searchParams } = new URL(requests.at(-1)!.url)
        expect(searchParams.get('status')).toBe('ONGOING')
        expect(searchParams.get('search')).toBe('12')
    })
})

const option = {
    packagingId: 1,
    name: 'Petit carton',
    lengthMm: 250,
    widthMm: 200,
    heightMm: 120,
    fillPercent: 32,
    totalWeightGrams: 790,
    shippingCents: 790,
    unavailableReason: null,
}
const proposal = {
    itemsVolumeMm3: 1_881_000,
    itemsWeightGrams: 640,
    fillRatePercent: 85,
    recommendedPackagingId: 1,
    packagings: [
        option,
        { ...option, packagingId: 2, name: 'Grand carton', shippingCents: 1390 },
        {
            ...option,
            packagingId: 3,
            name: 'Caisse',
            shippingCents: null,
            unavailableReason: 'Aucune tranche',
        },
    ],
    rejectedPackagings: [
        { packagingId: 4, name: 'Enveloppe', reason: 'Article trop grand : Tasse' },
    ],
}
const parcel = {
    packagingName: 'Grand carton',
    packagingLengthMm: 600,
    packagingWidthMm: 400,
    packagingHeightMm: 400,
    packagingWeightGrams: 750,
    itemsVolumeMm3: 1_881_000,
    fillRatePercent: 85,
    totalWeightGrams: 1390,
    shippingFeeLabel: 'Jusqu’à 5 kg',
    shippingCents: 1390,
}

test('validates another packaging than the recommended one, after a confirmation', async () => {
    let current: unknown = order
    const requests = mockApi({
        ...replies,
        'GET /commandes/12': () => ({ body: current }),
        'GET /commandes/12/conditionnement': { body: proposal },
        'POST /commandes/12/conditionnement': () => {
            current = { ...ongoing, parcel }
            return { body: current }
        },
    })
    const user = userEvent.setup()
    renderApp('/commandes/12')

    await user.click(await screen.findByRole('button', { name: 'Calculer le conditionnement' }))
    expect(await screen.findByLabelText('Petit carton (recommandé)')).toBeChecked()
    expect(screen.getByLabelText('Caisse')).toBeDisabled()
    expect(screen.getByText('Enveloppe : Article trop grand : Tasse')).toBeVisible()

    await user.click(screen.getByLabelText('Grand carton'))
    const button = screen.getByRole('button', { name: 'Valider le conditionnement' })
    await user.click(button)
    await answerDialog('Revenir')
    expect(requests.some(({ method }) => method === 'POST')).toBe(false)

    await user.click(button)
    await answerDialog('Continuer')
    expect(await screen.findByText('En préparation')).toBeVisible()
    expect(screen.getByText('13,90 € (Jusqu’à 5 kg)')).toBeVisible()
    expect(button).not.toBeInTheDocument()
    expect(requests.filter(({ method }) => method === 'POST')).toHaveLength(1)
    expect(await requests.find(({ method }) => method === 'POST')!.json()).toEqual({
        packagingId: 2,
    })
})

test('explains why no packaging is valid', async () => {
    mockApi({
        ...replies,
        'GET /commandes/12/conditionnement': {
            status: 422,
            body: { message: 'Aucun emballage ne convient à la commande 12' },
        },
    })
    const user = userEvent.setup()
    renderApp('/commandes/12')

    await user.click(await screen.findByRole('button', { name: 'Calculer le conditionnement' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Aucun emballage ne convient')
    expect(screen.queryByRole('button', { name: /Valider/ })).not.toBeInTheDocument()
})

test('keeps the choice and shows the shortage when the stock is insufficient', async () => {
    mockApi({
        ...replies,
        'GET /commandes/12/conditionnement': { body: proposal },
        'POST /commandes/12/conditionnement': {
            status: 422,
            body: { message: 'Stock insuffisant : Tasse (demandé 2, disponible 0)' },
        },
    })
    const user = userEvent.setup()
    renderApp('/commandes/12')

    await user.click(await screen.findByRole('button', { name: 'Calculer le conditionnement' }))
    await user.click(await screen.findByRole('button', { name: 'Valider le conditionnement' }))
    await answerDialog('Continuer')

    expect(await screen.findByRole('alert')).toHaveTextContent('disponible 0')
    expect(screen.getByLabelText('Petit carton (recommandé)')).toBeChecked()
})

test('is hidden from stock operators', async () => {
    mockApi({ 'GET /auth/me': { body: { ...operator, roles: ['OP_STOCK'] } } })
    renderApp('/commandes/nouvelle')

    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeVisible()
    const menu = screen.getByRole('navigation', { name: 'Menu principal' })
    expect(within(menu).queryByRole('link', { name: 'Commandes' })).not.toBeInTheDocument()
})
