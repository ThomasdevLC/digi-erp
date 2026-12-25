import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { mockApi, operator, renderApp } from '@/test/render-app'

const cup = {
    id: 1,
    itemId: 11,
    itemName: 'Tasse à fromage',
    quantity: 120,
    points: 40,
    valueCents: 1290,
    weightGrams: 320,
    lengthMm: 110,
    widthMm: 90,
    heightMm: 95,
    volumeMm3: 940_500,
}
const profile = { 'GET /auth/me': { body: operator } }
const page = (content: unknown[], totalPages = 1) => ({
    body: { content, totalElements: content.length, totalPages },
})

const lastSearch = (requests: Request[]) =>
    Object.fromEntries(new URL(requests.at(-1)!.url).searchParams)

describe('stocks page', () => {
    it('shows the quantities returned by the API', async () => {
        mockApi({
            ...profile,
            'GET /stocks': page([cup, { ...cup, id: 2, itemName: 'Livre', quantity: 0 }]),
        })
        renderApp('/stocks')

        expect(await screen.findByRole('cell', { name: 'Tasse à fromage' })).toBeInTheDocument()
        expect(screen.getByRole('cell', { name: '120' })).toBeInTheDocument()
        expect(screen.getAllByRole('cell', { name: '940,5' })).toHaveLength(2)
        // Written, for those who do not see the color
        expect(screen.getByRole('cell', { name: '0 Rupture' })).toBeInTheDocument()
        expect(screen.getAllByText('Rupture')).toHaveLength(1)
    })

    it('searches, sorts and changes page', async () => {
        const requests = mockApi({ ...profile, 'GET /stocks': page([cup], 3) })
        const router = renderApp('/stocks')

        await userEvent.click(await screen.findByRole('button', { name: 'Page suivante' }))
        await waitFor(() => expect(lastSearch(requests)).toMatchObject({ page: '1' }))

        await userEvent.type(screen.getByLabelText('Rechercher un article'), 'tasse')
        await waitFor(() =>
            expect(lastSearch(requests)).toMatchObject({ name: 'tasse', page: '0' }),
        )

        await userEvent.click(screen.getByRole('button', { name: 'Quantité' }))
        await userEvent.click(screen.getByRole('button', { name: 'Quantité' }))
        await waitFor(() =>
            expect(lastSearch(requests)).toMatchObject({
                name: 'tasse',
                sort: 'QUANTITY',
                direction: 'DESC',
            }),
        )
        expect(screen.getByRole('columnheader', { name: 'Quantité' })).toHaveAttribute(
            'aria-sort',
            'descending',
        )
        expect(router.state.location.search).toMatchObject({ name: 'tasse', sort: 'QUANTITY' })
    })

    it('tells that nothing matches', async () => {
        mockApi({ ...profile, 'GET /stocks': page([], 0) })
        renderApp('/stocks?name=xyz')

        expect(await screen.findByText('Aucun article trouvé.')).toBeInTheDocument()
        expect(screen.getByLabelText('Rechercher un article')).toHaveValue('xyz')
    })

    it('shows the error and lets the user retry', async () => {
        let broken = true
        mockApi({
            ...profile,
            'GET /stocks': () =>
                broken ? { status: 400, body: { message: 'Requête invalide' } } : page([cup]),
        })
        renderApp('/stocks')
        expect(await screen.findByRole('alert')).toHaveTextContent('Requête invalide')

        broken = false
        await userEvent.click(screen.getByRole('button', { name: 'Réessayer' }))

        expect(await screen.findByRole('cell', { name: '120' })).toBeInTheDocument()
    })
})
