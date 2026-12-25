import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const town = {
    id: 7,
    name: 'Bourg',
    postalCode: '01000',
    updatedBy: 'john@example.com',
    updatedAt: '2026-01-01T10:00:00Z',
}
const customer = {
    id: 4,
    civility: 'MRS',
    lastname: 'Durand',
    firstname: 'Alix',
    email: null,
    phone: null,
    addresses: [
        {
            id: 9,
            streetNumber: '1',
            streetName: 'rue A',
            addition1: null,
            addition2: null,
            addition3: null,
            townId: 7,
            townName: 'Bourg',
            postalCode: '01000',
        },
    ],
    updatedBy: 'anna@example.com',
    updatedAt: '2026-01-01T10:00:00Z',
}
const history = [
    {
        id: 1,
        action: 'CREATED',
        author: 'anna@example.com',
        createdAt: '2026-01-01T10:00:00Z',
        detail: 'Fiche client créée',
    },
]
const pageOf = (...content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})
const replies = {
    'GET /auth/me': { body: operator },
    'GET /clients': pageOf(customer),
    'GET /clients/4': { body: customer },
    'GET /clients/4/historique': { body: history },
    'GET /communes': pageOf(town),
    'GET /commandes': pageOf(),
}

test('creates a customer after choosing its town, then opens its page', async () => {
    const requests = mockApi({ ...replies, 'POST /clients': { status: 201, body: customer } })
    const user = userEvent.setup()
    const router = renderApp('/clients')

    await user.click(await screen.findByRole('button', { name: 'Créer un client' }))
    await user.type(screen.getByLabelText('Nom'), 'Durand')
    await user.type(screen.getByLabelText('Prénom'), 'Alix')
    await user.type(screen.getByLabelText('Numéro'), '1')
    await user.type(screen.getByLabelText('Voie'), 'rue A')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))
    expect(await screen.findByText('La commune est requise')).toBeVisible()

    await user.type(screen.getByLabelText(/Rechercher une commune/), '010')
    await screen.findByRole('option', { name: '01000 Bourg' })
    await user.selectOptions(screen.getByLabelText('Commune'), '01000 Bourg')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findByRole('heading', { name: 'Mme Alix Durand' })).toBeVisible()
    expect(router.state.location.pathname).toBe('/clients/4')
    expect(await screen.findByText('Fiche client créée')).toBeVisible()
    const search = requests.find(({ url }) => url.includes('/communes'))!
    expect(new URL(search.url).searchParams.get('search')).toBe('010')
    expect(await requests.find(({ method }) => method === 'POST')!.json()).toMatchObject({
        civility: null,
        lastname: 'Durand',
        addresses: [{ streetNumber: '1', streetName: 'rue A', townId: 7 }],
    })
})

test('updates a customer, keeping the identifier of its addresses', async () => {
    const requests = mockApi({ ...replies, 'PUT /clients/4': { body: customer } })
    const user = userEvent.setup()
    renderApp('/clients/4')

    await user.click(await screen.findByRole('button', { name: 'Modifier' }))
    expect(screen.queryByRole('button', { name: /Retirer/ })).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Ajouter une adresse' }))
    await user.click(screen.getByRole('button', { name: 'Retirer l’adresse 2' }))
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))

    await waitFor(() =>
        expect(screen.queryByRole('button', { name: 'Enregistrer' })).not.toBeInTheDocument(),
    )
    expect(await requests.find(({ method }) => method === 'PUT')!.json()).toMatchObject({
        addresses: [{ id: 9, townId: 7 }],
    })
})

test('deletes a customer after a confirmation and goes back to the list', async () => {
    const requests = mockApi({ ...replies, 'DELETE /clients/4': { status: 204 } })
    const user = userEvent.setup()
    const router = renderApp('/clients/4')

    const button = await screen.findByRole('button', { name: 'Supprimer' })
    await user.click(button)
    await answerDialog('Fermer')
    expect(requests.some(({ method }) => method === 'DELETE')).toBe(false)

    await user.click(button)
    await answerDialog('Continuer')

    expect(await screen.findByRole('heading', { name: 'Clients' })).toBeVisible()
    expect(router.state.location.pathname).toBe('/clients')
    expect(requests.filter(({ method }) => method === 'DELETE')).toHaveLength(1)
})

test('searches and sorts customers', async () => {
    const requests = mockApi(replies)
    const user = userEvent.setup()
    renderApp('/clients')

    await user.click(await screen.findByRole('button', { name: 'Email' }))
    await user.type(screen.getByLabelText(/Rechercher par nom/), 'dur')

    await waitFor(() => {
        const { searchParams } = new URL(requests.at(-1)!.url)
        expect(searchParams.get('search')).toBe('dur')
        expect(searchParams.get('sort')).toBe('EMAIL')
    })
})

test('is hidden from stock operators', async () => {
    mockApi({ 'GET /auth/me': { body: { ...operator, roles: ['OP_STOCK'] } } })
    renderApp('/clients/4')

    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeVisible()
    const menu = screen.getByRole('navigation', { name: 'Menu principal' })
    expect(within(menu).queryByRole('link', { name: 'Clients' })).not.toBeInTheDocument()
})
