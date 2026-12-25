import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, it } from 'vitest'
import { admin, mockApi, operator, renderApp } from '@/test/render-app'

const date = '2026-01-01T10:00:00Z'
const order = {
    id: 12,
    customerId: 4,
    customerLastname: 'Durand',
    customerFirstname: 'Alix',
    status: 'DONE',
    comment: null,
    deliveryAddress: {
        streetNumber: '1',
        streetName: 'rue A',
        addition1: null,
        addition2: null,
        addition3: null,
        townName: 'Bourg',
        postalCode: '01000',
    },
    lines: [],
    totalPoints: 0,
    totalValueCents: 0,
    parcel: null,
    trackingNumber: null,
    createdAt: date,
    processedAt: date,
    shippedAt: date,
    updatedBy: 'anna@example.com',
    updatedAt: date,
}
const message = {
    subject: 'Commande n° 12',
    body: 'Bonjour <b>Alix</b>,\nMerci.',
    recipient: 'alix@example.com',
    unavailableReason: null,
}
const orderReplies = (status = 'DONE') => ({
    'GET /auth/me': { body: operator },
    'GET /commandes/12': { body: { ...order, status } },
    'GET /commandes/12/historique': { body: [] },
})
const CONFIRMATION = '/commandes/12/communications/confirmation'

it('previews a message as plain text, then sends it on demand and again after a failure', async () => {
    let failing = true
    const requests = mockApi({
        ...orderReplies(),
        'GET /commandes/12/communications/avis-expedition': { body: message },
        'POST /commandes/12/communications/avis-expedition/envoi': () =>
            failing
                ? { status: 503, body: { message: 'L’email n’a pas pu être envoyé' } }
                : { body: message },
    })
    renderApp('/commandes/12')
    await userEvent.click(
        await screen.findByRole('button', { name: 'Aperçu de l’avis d’expédition' }),
    )

    const preview = await screen.findByRole('figure', { name: 'Aperçu du message' })
    expect(preview).toHaveTextContent('Bonjour <b>Alix</b>,')
    expect(requests.every(({ method }) => method === 'GET')).toBe(true)

    await userEvent.click(screen.getByRole('button', { name: 'Envoyer à alix@example.com' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('n’a pas pu être envoyé')

    failing = false
    await userEvent.click(screen.getByRole('button', { name: 'Envoyer à alix@example.com' }))
    expect(await screen.findByText('Email envoyé.')).toBeVisible()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
})

it('keeps the preview and the letter when the email cannot be sent', async () => {
    mockApi({
        ...orderReplies('PENDING'),
        [`GET ${CONFIRMATION}`]: {
            body: { ...message, recipient: null, unavailableReason: 'Ce client n’a pas d’email' },
        },
    })
    renderApp('/commandes/12')
    await userEvent.click(await screen.findByRole('button', { name: 'Aperçu de la confirmation' }))

    expect(await screen.findByText('Ce client n’a pas d’email')).toBeVisible()
    expect(screen.getByRole('button', { name: 'Courrier (PDF)' })).toBeEnabled()
    expect(screen.queryByRole('button', { name: /^Envoyer/ })).not.toBeInTheDocument()
    // Neither shipped nor packed yet
    expect(screen.queryByRole('button', { name: /avis/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Bon de/ })).not.toBeInTheDocument()
})

it('sends the replenishment message to the typed address', async () => {
    const requests = mockApi({
        'GET /auth/me': { body: admin },
        'GET /reapprovisionnement': { body: { ...message, recipient: null } },
        'POST /reapprovisionnement/envoi': () =>
            requests.filter(({ method }) => method === 'POST').length === 1
                ? {
                      status: 400,
                      body: {
                          message: 'Requête invalide',
                          fieldErrors: { recipient: 'L’email est mal formé' },
                      },
                  }
                : { body: message },
    })
    renderApp('/reapprovisionnement')
    const field = await screen.findByLabelText('Adresse email du destinataire')
    await userEvent.type(field, 'abc{Enter}')
    await waitFor(() => expect(field).toHaveAccessibleDescription('L’email est mal formé'))

    await userEvent.clear(field)
    await userEvent.type(field, 'achats@example.com{Enter}')

    expect(await screen.findByText('Email envoyé.')).toBeVisible()
    await expect(requests.at(-1)!.json()).resolves.toEqual({ recipient: 'achats@example.com' })
})

it('explains that nothing has to be replenished, without empty message', async () => {
    mockApi({
        'GET /auth/me': { body: admin },
        'GET /reapprovisionnement': { status: 422, body: { message: 'Aucun article' } },
    })
    renderApp('/reapprovisionnement')

    expect(await screen.findByRole('alert')).toHaveTextContent('Aucun article')
    expect(screen.queryByRole('figure')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Télécharger/ })).not.toBeInTheDocument()
})

it('shows the parcels by month and by packaging to parcel operators', async () => {
    mockApi({
        'GET /auth/me': { body: operator },
        'GET /statistiques/colis': {
            body: {
                months: [
                    { month: '2026-01', createdOrders: 3, shippedOrders: 2 },
                    { month: '2026-02', createdOrders: 0, shippedOrders: 0 },
                ],
                packagings: [
                    { packagingName: 'Carton', parcels: 1 },
                    { packagingName: null, parcels: 1 },
                ],
                totalWeightGrams: 1500,
                shippingCents: 1580,
            },
        },
    })
    renderApp('/statistiques?start=2026-01-01&end=2026-02-28')

    const months = within(await screen.findByRole('table', { name: 'Activité par mois' }))
    expect(months.getByRole('row', { name: 'janvier 2026 3 2' })).toBeVisible()
    expect(months.getByRole('row', { name: 'février 2026 0 0' })).toBeVisible()
    const packagings = within(screen.getByRole('table', { name: 'Colis par emballage' }))
    expect(packagings.getByRole('row', { name: 'Carton 1' })).toBeVisible()
    expect(packagings.getByRole('row', { name: 'Non enregistré 1' })).toBeVisible()
    expect(screen.getByText(/^1\s500 g$/)).toBeVisible()
    expect(screen.getByText(/^15,80\s€$/)).toBeVisible()
})

it.each(['/statistiques', '/reapprovisionnement'])('refuses %s to the wrong role', async (path) => {
    const roles = path === '/statistiques' ? ['OP_STOCK'] : ['OP_COLIS']
    mockApi({ 'GET /auth/me': { body: { ...operator, roles } } })
    const router = renderApp(path)

    await waitFor(() => expect(router.state.location.pathname).toBe('/acces-refuse'))
})
