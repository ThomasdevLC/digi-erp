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

test('creates an item, entering its value in euros and never its volume', async () => {
    const requests = mockApi({
        'GET /auth/me': { body: admin },
        'GET /articles': pageOf(mug),
        'POST /articles': { status: 201, body: { ...mug, id: 2 } },
    })
    const user = userEvent.setup()
    renderApp('/parametres-metier')

    const row = await screen.findByRole('row', { name: /^Tasse/ })
    expect(row).toHaveTextContent('720')
    expect(row).toHaveTextContent('12,90 €')

    await user.click(screen.getByRole('button', { name: 'Créer un article' }))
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
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))
    expect(await screen.findByText('Entrez un nombre entier')).toBeVisible()
    expect(screen.getByText(/Entrez un montant en euros/)).toBeVisible()

    await user.clear(screen.getByLabelText('Hauteur (mm)'))
    await user.type(screen.getByLabelText('Hauteur (mm)'), '8')
    await user.clear(screen.getByLabelText('Valeur (€)'))
    await user.type(screen.getByLabelText('Valeur (€)'), '19,99')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))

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
        'GET /auth/me': { body: admin },
        'GET /articles': pageOf(mug),
        'PUT /articles/1': { status: 409, body: { message: 'L’article Tasse existe déjà' } },
    })
    const user = userEvent.setup()
    renderApp('/parametres-metier')

    await user.click(await screen.findByRole('button', { name: 'Modifier Tasse' }))
    expect(screen.getByLabelText('Valeur (€)')).toHaveValue('12,90')
    await user.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('existe déjà')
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
    mockApi({ 'GET /auth/me': { body: admin }, 'GET /articles': pageOf() })
    renderApp('/parametres-metier')
    const nav = await screen.findByRole('navigation', { name: 'Référentiels' })
    expect(within(nav).getAllByRole('link')).toHaveLength(5)
})

test('is refused to an operator', async () => {
    mockApi({ 'GET /auth/me': { body: operator } })
    renderApp('/parametres-metier')
    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeVisible()
})
