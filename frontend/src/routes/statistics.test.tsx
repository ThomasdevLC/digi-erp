import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, it } from 'vitest'
import { toParisDay } from '@/lib/format'
import { admin, mockApi, operator, renderApp } from '@/test/render-app'

const activity = {
    createdOrders: 12,
    shippedOrders: 8,
    averageDelaySeconds: 93_600,
    shippedPoints: 950,
    shippedValueCents: 123_450,
    shippingCents: 6320,
    topItems: [{ itemId: 1, itemName: 'Tasse', quantity: 21 }],
}
const replies = {
    'GET /auth/me': { body: admin },
    'GET /indicateurs/etat-actuel': {
        body: { pendingOrders: 4, ongoingOrders: 2, outOfStockItems: ['Livre', 'Sac'] },
    },
}
const lastPeriod = (requests: Request[]) => {
    const calls = requests.filter(({ url }) => url.includes('/activite'))
    return Object.fromEntries(new URL(calls.at(-1)!.url).searchParams)
}

it('shows the current month by default, apart from the current state', async () => {
    const requests = mockApi({ ...replies, 'GET /indicateurs/activite': { body: activity } })
    // An unreadable date in the address is ignored
    renderApp('/indicateurs?start=2026')

    const section = within(await screen.findByRole('region', { name: 'Activité' }))
    expect(await section.findByText('1 j 2 h')).toBeVisible()
    expect(section.getByText(/^1\s234,50\s€$/)).toBeVisible()
    expect(section.getByRole('row', { name: 'Tasse 21' })).toBeVisible()
    const state = within(screen.getByRole('region', { name: 'État actuel' }))
    expect(await state.findByText('2 : Livre, Sac')).toBeVisible()
    const today = toParisDay(new Date())
    expect(lastPeriod(requests)).toEqual({ start: `${today.slice(0, 8)}01`, end: today })
})

it('explains an invalid period next to its field, without old figures', async () => {
    let valid = true
    const requests = mockApi({
        ...replies,
        'GET /indicateurs/activite': () =>
            valid
                ? { body: { ...activity, averageDelaySeconds: null, topItems: [] } }
                : {
                      status: 400,
                      body: {
                          message: 'Requête invalide',
                          fieldErrors: { end: 'La date de fin ne peut pas être avant' },
                      },
                  },
    })
    renderApp('/indicateurs?start=2026-01-01&end=2026-01-31')
    expect(await screen.findByText('Aucune expédition')).toBeVisible()

    valid = false
    fireEvent.change(screen.getByLabelText('Au (inclus)'), { target: { value: '2025-01-01' } })
    await userEvent.click(screen.getByRole('button', { name: 'Afficher' }))

    await waitFor(() =>
        expect(screen.getByLabelText('Au (inclus)')).toHaveAccessibleDescription(
            'La date de fin ne peut pas être avant',
        ),
    )
    expect(lastPeriod(requests)).toEqual({ start: '2026-01-01', end: '2025-01-01' })
    expect(screen.queryByText('Commandes créées')).not.toBeInTheDocument()
})

it('is restricted to administrators', async () => {
    mockApi({ 'GET /auth/me': { body: operator } })
    const router = renderApp('/indicateurs')

    await waitFor(() => expect(router.state.location.pathname).toBe('/acces-refuse'))
})
