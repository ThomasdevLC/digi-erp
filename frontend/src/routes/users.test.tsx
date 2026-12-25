import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { admin, answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const api = {
    'GET /auth/me': { body: admin },
    'GET /utilisateurs': { body: [admin, { ...operator, active: false }] },
    'GET /roles': {
        body: [
            { id: 1, roleLabel: 'ADMIN' },
            { id: 2, roleLabel: 'OP_COLIS' },
        ],
    },
}

describe('users page', () => {
    it('lists the accounts with their roles and status', async () => {
        mockApi(api)
        renderApp('/utilisateurs')

        const anna = await screen.findByRole('row', { name: /anna@example.com/ })
        expect(within(anna).getByText('Désactivé')).toBeInTheDocument()
        expect(within(anna).getByText('Opérateur colis')).toBeInTheDocument()
        expect(
            within(screen.getByRole('row', { name: /john@example.com/ })).getByText('Actif'),
        ).toBeInTheDocument()
    })

    it('counts the accounts by role, then searches and paginates them', async () => {
        const others = Array.from({ length: 10 }, (_, index) => ({
            ...operator,
            id: index + 10,
            firstname: `Zoé${index}`,
            email: `zoe${index}@example.com`,
            roles: ['OP_COLIS', 'OP_STOCK'],
        }))
        mockApi({ ...api, 'GET /utilisateurs': { body: [admin, ...others] } })
        renderApp('/utilisateurs')

        const card = async (name: string) => within(await screen.findByRole('region', { name }))
        expect((await card('Total utilisateurs')).getByText('11')).toBeVisible()
        expect((await card('Administrateurs')).getByText('1')).toBeVisible()
        expect((await card('Opérateurs colis')).getByText('10')).toBeVisible()
        expect((await card('Opérateurs stock')).getByText('10')).toBeVisible()

        expect(screen.queryByText('zoe9@example.com')).not.toBeInTheDocument()
        await userEvent.click(screen.getByRole('button', { name: 'Page suivante' }))
        expect(screen.getByText('zoe9@example.com')).toBeVisible()

        await userEvent.type(screen.getByLabelText('Rechercher un utilisateur'), 'JOHN@')
        expect(await screen.findByText('1 utilisateur(s) trouvé(s)')).toBeVisible()
        expect(screen.getByText('john@example.com')).toBeVisible()
        expect(screen.queryByRole('button', { name: 'Page suivante' })).not.toBeInTheDocument()
    })

    it('checks the form before sending it', async () => {
        const requests = mockApi(api)
        renderApp('/utilisateurs')
        await userEvent.click(await screen.findByRole('button', { name: 'Créer un utilisateur' }))
        await screen.findByLabelText('Opérateur colis')

        await userEvent.type(screen.getByLabelText('Mot de passe'), `Aa1-${'é'.repeat(35)}`)
        await userEvent.click(screen.getByRole('button', { name: 'Valider' }))

        expect(await screen.findByText('Le prénom est requis')).toBeInTheDocument()
        expect(screen.getByLabelText('Prénom')).toBeInvalid()
        expect(screen.getByText(/72 octets/)).toBeInTheDocument()
        expect(screen.getByText('Au moins un rôle est obligatoire')).toBeInTheDocument()
        expect(requests.some(({ method }) => method === 'POST')).toBe(false)
    })

    it('creates an account and shows the refusal of the API', async () => {
        let refused = true
        const requests = mockApi({
            ...api,
            'POST /utilisateurs': () =>
                refused
                    ? { status: 409, body: { message: "L'email new@example.com est déjà utilisé" } }
                    : { status: 201, body: { ...operator, id: 3 } },
        })
        renderApp('/utilisateurs')
        await userEvent.click(await screen.findByRole('button', { name: 'Créer un utilisateur' }))
        await userEvent.click(await screen.findByLabelText('Opérateur colis'))
        await userEvent.type(screen.getByLabelText('Prénom'), 'New')
        await userEvent.type(screen.getByLabelText('Nom'), 'User')
        await userEvent.type(screen.getByLabelText('Email'), 'new@example.com')
        await userEvent.type(screen.getByLabelText('Mot de passe'), 'Secret-1')

        await userEvent.click(screen.getByRole('button', { name: 'Valider' }))
        expect(await screen.findByRole('alert')).toHaveTextContent('est déjà utilisé')

        refused = false
        await userEvent.click(screen.getByRole('button', { name: 'Valider' }))
        await waitFor(() => expect(screen.queryByRole('form')).not.toBeInTheDocument())
        const creation = requests.filter(({ method }) => method === 'POST').at(-1)
        expect(await creation?.json()).toEqual({
            firstname: 'New',
            lastname: 'User',
            email: 'new@example.com',
            password: 'Secret-1',
            roles: ['OP_COLIS'],
        })
    })

    it('asks before losing what was typed, and only then', async () => {
        const requests = mockApi(api)
        const user = userEvent.setup()
        renderApp('/utilisateurs')
        const button = await screen.findByRole('button', { name: 'Créer un utilisateur' })

        await user.click(button)
        await user.keyboard('{Escape}')
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

        await user.click(button)
        await user.type(screen.getByLabelText('Prénom'), 'New')
        await user.keyboard('{Escape}')
        const question = { name: /^Abandonner la saisie/ }
        await user.click(
            within(screen.getByRole('dialog', question)).getByRole('button', { name: 'Revenir' }),
        )
        expect(screen.getByLabelText('Prénom')).toHaveValue('New')

        await user.click(screen.getByRole('button', { name: 'Annuler' }))
        await user.click(
            within(screen.getByRole('dialog', question)).getByRole('button', { name: 'Continuer' }),
        )
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
        expect(requests.some(({ method }) => method === 'POST')).toBe(false)
    })

    it('updates an account without touching its password', async () => {
        const requests = mockApi({ ...api, 'PATCH /utilisateurs/2': { body: operator } })
        renderApp('/utilisateurs')
        await userEvent.click(
            await screen.findByRole('button', { name: 'Modifier anna@example.com' }),
        )
        await userEvent.click(await screen.findByLabelText('Administrateur'))

        await userEvent.click(screen.getByRole('button', { name: 'Valider' }))

        await waitFor(() => expect(screen.queryByRole('form')).not.toBeInTheDocument())
        const update = requests.find(({ method }) => method === 'PATCH')
        const body: unknown = await update?.json()
        expect(body).toMatchObject({ firstname: 'John', roles: ['ADMIN', 'OP_COLIS'] })
        expect(body).not.toHaveProperty('password')
    })

    it('enables an account and shows why disabling the last admin is refused', async () => {
        const message =
            'Opération impossible : john@example.com est le dernier administrateur actif'
        const requests = mockApi({
            ...api,
            'PATCH /utilisateurs/2': { body: operator },
            'PATCH /utilisateurs/1': { status: 409, body: { message } },
        })
        renderApp('/utilisateurs')

        await userEvent.click(
            await screen.findByRole('button', { name: 'Réactiver anna@example.com' }),
        )
        await waitFor(() => expect(requests.some(({ method }) => method === 'PATCH')).toBe(true))
        expect(await requests.find(({ method }) => method === 'PATCH')?.json()).toEqual({
            active: true,
        })

        // Only what cuts somebody off asks for a confirmation
        const patches = () => requests.filter(({ method }) => method === 'PATCH')
        const button = screen.getByRole('button', { name: 'Désactiver john@example.com' })
        await waitFor(() => expect(button).toBeEnabled())
        await userEvent.click(button)
        await answerDialog('Revenir')
        expect(patches()).toHaveLength(1)

        await userEvent.click(button)
        await answerDialog('Continuer')
        expect(await screen.findByRole('alert')).toHaveTextContent(message)
        expect(patches()).toHaveLength(2)
    })
})
