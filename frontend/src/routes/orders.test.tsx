import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test, vi } from 'vitest'
import { mockApi, operator, renderApp } from '@/test/render-app'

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
    await user.type(screen.getByLabelText('Rechercher un article'), 'tas')
    await screen.findByRole('option', { name: 'Tasse (en stock : 5)' })
    await user.selectOptions(screen.getByLabelText('Ajouter un article'), 'Tasse (en stock : 5)')
    const quantity = screen.getByLabelText('Quantité de Tasse')
    await user.clear(quantity)
    await user.type(quantity, '6')
    expect(screen.getByText(/^Total/)).toHaveTextContent('240 points, 77,40 €')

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
    vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true)
    const user = userEvent.setup()
    renderApp('/commandes/12')

    await user.type(await screen.findByLabelText('Numéro de suivi (facultatif)'), 'AB1')
    expect(screen.queryByRole('button', { name: 'Modifier' })).not.toBeInTheDocument()
    const button = screen.getByRole('button', { name: 'Expédier la commande' })
    await user.click(button)
    expect(requests.some(({ method }) => method === 'POST')).toBe(false)

    await user.click(button)
    expect(await screen.findByText('Expédiée')).toBeVisible()
    expect(button).not.toBeInTheDocument()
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
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const user = userEvent.setup()
    renderApp('/commandes/12')

    await user.click(await screen.findByRole('button', { name: 'Expédier la commande' }))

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

test('is hidden from stock operators', async () => {
    mockApi({ 'GET /auth/me': { body: { ...operator, roles: ['OP_STOCK'] } } })
    renderApp('/commandes/nouvelle')

    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeVisible()
    const menu = screen.getByRole('navigation', { name: 'Menu principal' })
    expect(within(menu).queryByRole('link', { name: 'Commandes' })).not.toBeInTheDocument()
})
