import { screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { admin, mockApi, operator, renderApp } from '@/test/render-app'

const month = (name: string, createdOrders: number, shippedOrders: number) => ({
    month: name,
    createdOrders,
    shippedOrders,
})
const PERIODS: Record<string, ReturnType<typeof month>[]> = {
    '2026-03-01 2026-03-01': [month('2026-03', 5, 0)],
    '2026-02-28 2026-02-28': [month('2026-02', 2, 0)],
    '2026-02-01 2026-03-01': [month('2026-02', 30, 9), month('2026-03', 5, 4)],
    '2026-01-01 2026-03-01': [
        month('2026-01', 10, 8),
        month('2026-02', 30, 9),
        month('2026-03', 5, 4),
    ],
}
const TOTALS: Record<string, number> = { DONE: 6, ONGOING: 3, PENDING: 1 }
const order = (id: number) => ({
    id,
    customerId: 4,
    customerLastname: 'Durand',
    customerFirstname: 'Alix',
    status: 'ONGOING',
    totalPoints: 0,
    totalValueCents: 0,
    trackingNumber: null,
    createdAt: '2026-02-28T10:00:00Z',
    shippedAt: null,
})
const body = [
    'État du 01/03/2026 à 11:00',
    '',
    'Articles en rupture :',
    '- Livre',
    '',
    "Articles sous le seuil d'alerte de 10 :",
    '- Set à raclette : 9 en stock',
].join('\n')

const parcels = {
    'GET /statistiques/colis': ({ url }: Request) => {
        const { searchParams } = new URL(url)
        const months = PERIODS[`${searchParams.get('start')} ${searchParams.get('end')}`]
        return { body: { months, packagings: [], totalWeightGrams: 0, shippingCents: 0 } }
    },
    'GET /commandes': ({ url }: Request) => {
        const status = new URL(url).searchParams.get('status')
        const content = [16, 15, 14, 13, 12, 11].map(order)
        return {
            body: { content, totalElements: status ? TOTALS[status] : 10, totalPages: 1 },
        }
    },
}
const alerts = {
    'GET /reapprovisionnement': {
        body: { subject: 'Stocks', body, recipient: null, unavailableReason: null },
    },
}
const delay = {
    'GET /indicateurs/activite': {
        body: {
            createdOrders: 0,
            shippedOrders: 0,
            averageDelaySeconds: 9000,
            shippedPoints: 0,
            shippedValueCents: 0,
            shippingCents: 0,
            topItems: [],
        },
    },
}
const card = async (name: string) => within(await screen.findByRole('region', { name }))

// Half past midnight in Paris: the day before in UTC, and the first day of a month
beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-02-28T23:30:00Z') })
})
afterEach(() => {
    vi.useRealTimers()
})

test('shows every figure to administrators', async () => {
    mockApi({ 'GET /auth/me': { body: admin }, ...parcels, ...alerts, ...delay })
    renderApp('/')

    const today = await card('Commandes du jour')
    expect(await today.findByText('5')).toBeVisible()
    expect(await today.findByText('+3 depuis hier')).toBeVisible()
    const ongoing = await card('En préparation')
    expect(await ongoing.findByText('3')).toBeVisible()
    expect(await ongoing.findByText(/de la création à l’expédition.* : 2 h 30 min$/)).toBeVisible()
    const shipped = await card('Colis expédiés ce mois-ci')
    expect(await shipped.findByText('4')).toBeVisible()
    expect(shipped.getByText('-5 par rapport au mois précédent')).toBeVisible()
    expect(await (await card('Alertes stock')).findByText('2')).toBeVisible()

    const volume = await card('Volume de commandes')
    expect(await volume.findByText(/\(2026\) - Total : 45$/)).toBeVisible()
    expect(volume.getByRole('row', { name: 'février 2026 30' })).toBeInTheDocument()
    const recent = await card('Commandes récentes')
    expect(await recent.findAllByRole('link', { name: /Ouvrir la commande/ })).toHaveLength(5)
    const statuses = (await card('Statut des commandes')).getAllByRole('listitem')
    expect(statuses.map(({ textContent }) => textContent)).toEqual([
        'Expédiée660 %',
        'En préparation330 %',
        'En attente110 %',
    ])
})

test('neither asks nor shows the stocks and the delay to parcel operators', async () => {
    const requests = mockApi({ 'GET /auth/me': { body: operator }, ...parcels })
    renderApp('/')

    expect(await (await card('En préparation')).findByText('Commandes à expédier')).toBeVisible()
    expect(screen.queryByRole('region', { name: 'Alertes stock' })).not.toBeInTheDocument()
    await waitFor(() => expect(screen.queryByRole('status')).not.toBeInTheDocument())
    expect(requests.some(({ url }) => /indicateurs|reapprovisionnement/.test(url))).toBe(false)
})

test('only shows the items to replenish to stock operators', async () => {
    const account = { ...operator, roles: ['OP_STOCK'] }
    const requests = mockApi({ 'GET /auth/me': { body: account }, ...alerts })
    renderApp('/')

    const list = await card('Articles à réapprovisionner')
    expect(await list.findByText('Livre')).toBeVisible()
    expect(list.getByText('Set à raclette : 9 en stock')).toBeVisible()
    expect(screen.queryByRole('region', { name: /ommande|Colis/ })).not.toBeInTheDocument()
    expect(requests.map(({ url }) => new URL(url).pathname)).toEqual([
        '/api/auth/me',
        '/api/reapprovisionnement',
    ])
})

test('shows zero when nothing has to be replenished, and an error otherwise', async () => {
    const account = { ...operator, roles: ['OP_STOCK'] }
    let status = 422
    mockApi({
        'GET /auth/me': { body: account },
        'GET /reapprovisionnement': () => ({ status, body: { message: 'Refus' } }),
    })
    const router = renderApp('/')

    expect(await (await card('Alertes stock')).findByText('0')).toBeVisible()
    expect(screen.getByText('Aucun article à réapprovisionner.')).toBeVisible()

    status = 403
    await router.navigate({ to: '/acces-refuse' })
    await router.navigate({ to: '/' })
    expect(await (await card('Alertes stock')).findByRole('alert')).toHaveTextContent('Refus')
})
