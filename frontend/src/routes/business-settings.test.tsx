import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { admin, answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const trace = { updatedBy: 'john@example.com', updatedAt: '2026-01-01T10:00:00Z' }
const pageOf = (...content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})

test('deletes only after a confirmation, and shows a refusal', async () => {
    const town = { id: 3, name: 'Bourg', postalCode: '01000', ...trace }
    const requests = mockApi({
        'GET /auth/me': { body: admin },
        'GET /communes': pageOf(town),
        'DELETE /communes/3': { status: 409, body: { message: 'Commune utilisée' } },
    })
    const user = userEvent.setup()
    renderApp('/parametres-metier?section=communes')
    const button = await screen.findByRole('button', { name: 'Supprimer Bourg (01000)' })

    await user.click(button)
    expect(screen.getByRole('dialog')).toHaveAccessibleDescription(/Bourg \(01000\)/)
    await answerDialog('Revenir')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(requests.some(({ method }) => method === 'DELETE')).toBe(false)

    await user.click(button)
    await answerDialog('Continuer')
    expect(await screen.findByRole('alert')).toHaveTextContent('Commune utilisée')
    expect(requests.filter(({ method }) => method === 'DELETE')).toHaveLength(1)
})

test('changes the fill rate within its limits', async () => {
    const rate = { code: 'PACKAGING_FILL_RATE', label: 'Taux', value: 85, min: 1, max: 100 }
    const requests = mockApi({
        'GET /auth/me': { body: admin },
        'GET /parametres': { body: [{ ...rate, ...trace }] },
        'PUT /parametres/PACKAGING_FILL_RATE': { body: { ...rate, ...trace, value: 90 } },
    })
    const user = userEvent.setup()
    renderApp('/parametres-metier?section=parametres')
    const input = await screen.findByLabelText('Taux')

    await user.clear(input)
    await user.type(input, '101')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))
    expect(screen.getByText('Entre 1 et 100')).toBeVisible()

    await user.clear(input)
    await user.type(input, '90')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))
    expect(await screen.findByText('Paramètre enregistré.')).toBeVisible()
    const sent = requests.filter(({ method }) => method === 'PUT')
    expect(sent).toHaveLength(1)
    expect(await sent[0].json()).toEqual({ value: 90 })
})

test('lists every reference', async () => {
    mockApi({ 'GET /auth/me': { body: admin }, 'GET /communes': pageOf() })
    renderApp('/parametres-metier')
    const nav = await screen.findByRole('navigation', { name: 'Référentiels' })
    expect(within(nav).getAllByRole('link')).toHaveLength(3)
})

test.each([
    ['articles', '/catalogue', 'Gestion du catalogue'],
    ['emballages', '/conditionnement', 'Gestion des conditionnements'],
])('sends the previous address of %s to its page', async (section, path, title) => {
    mockApi({ 'GET /auth/me': { body: admin } })
    const router = renderApp(`/parametres-metier?section=${section}`)
    expect(await screen.findByRole('heading', { name: title })).toBeVisible()
    expect(router.state.location.pathname).toBe(path)
})

test('is refused to an operator', async () => {
    mockApi({ 'GET /auth/me': { body: operator } })
    renderApp('/parametres-metier')
    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeVisible()
})
