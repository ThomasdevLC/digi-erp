import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { useAuthStore } from '@/store/auth.store'
import { admin, mockApi, operator, renderApp } from '@/test/render-app'

async function submitLogin() {
    await userEvent.type(await screen.findByLabelText('Adresse de messagerie'), 'john@example.com')
    await userEvent.type(screen.getByLabelText('Mot de passe'), 'Secret-1')
    await userEvent.click(screen.getByRole('button', { name: 'Se connecter' }))
}

describe('authentication', () => {
    it('asks for a login, then opens the requested page with the token', async () => {
        const requests = mockApi({
            'POST /auth/login': { body: { token: 'new-jwt', expiresIn: 1 } },
            'GET /auth/me': { body: admin },
            'GET /utilisateurs': { body: [admin] },
        })
        const router = renderApp('/utilisateurs', { token: null })

        await submitLogin()

        expect(
            await screen.findByRole('heading', { name: 'Gestion des utilisateurs' }),
        ).toBeInTheDocument()
        expect(router.state.location.pathname).toBe('/utilisateurs')
        expect(requests.at(-1)?.headers.get('Authorization')).toBe('Bearer new-jwt')
        expect(sessionStorage.getItem('digicheese-session')).toContain('new-jwt')
    })

    it('shows the message of the API for wrong credentials', async () => {
        mockApi({
            'POST /auth/login': { status: 401, body: { message: 'Identifiants invalides' } },
        })
        renderApp('/connexion', { token: null })

        await submitLogin()

        expect(await screen.findByRole('alert')).toHaveTextContent('Identifiants invalides')
        expect(useAuthStore.getState().token).toBeNull()
    })

    it('never redirects to another site', async () => {
        mockApi({
            'POST /auth/login': { body: { token: 'jwt' } },
            'GET /auth/me': { body: admin },
        })
        const router = renderApp('/connexion?redirect=%2F%2Fevil.example', { token: null })

        await submitLogin()

        await screen.findByRole('heading', { name: 'Tableau de bord' })
        expect(router.state.location.pathname).toBe('/')
    })

    it('goes back to the login page when the API refuses the token', async () => {
        mockApi({ 'GET /auth/me': { status: 401, body: { message: 'Session expirée' } } })
        const router = renderApp('/stocks', { token: 'expired' })

        expect(await screen.findByText(/Votre session est terminée/)).toBeInTheDocument()
        expect(router.state.location.search).toEqual({ redirect: '/stocks' })
        expect(useAuthStore.getState().token).toBeNull()
    })

    it.each([204, 500])('forgets the session at logout (API answer: %s)', async (status) => {
        const requests = mockApi({
            'GET /auth/me': { body: admin },
            'POST /auth/logout': { status },
        })
        renderApp('/')

        await userEvent.click(await screen.findByRole('button', { name: 'Se déconnecter' }))

        expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
        expect(requests.at(-1)?.headers.get('Authorization')).toBe('Bearer jwt')
        expect(sessionStorage.getItem('digicheese-session')).not.toContain('jwt')
    })

    it('limits the menu and the pages to the role of the user', async () => {
        mockApi({ 'GET /auth/me': { body: operator } })
        const router = renderApp('/utilisateurs')

        expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeInTheDocument()
        expect(router.state.location.pathname).toBe('/acces-refuse')
        expect(screen.getByRole('link', { name: 'Stocks' })).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Utilisateurs' })).not.toBeInTheDocument()
    })

    it.each([
        ['/roles', 'Rôles', 'OP_COLIS'],
        ['/roles', 'Rôles', 'OP_STOCK'],
        ['/catalogue', 'Catalogue', 'OP_COLIS'],
        ['/catalogue', 'Catalogue', 'OP_STOCK'],
        ['/conditionnement', 'Conditionnement', 'OP_COLIS'],
        ['/conditionnement', 'Conditionnement', 'OP_STOCK'],
        ['/parametres-metier', 'Paramètres métier', 'OP_COLIS'],
        ['/indicateurs', 'Indicateurs', 'OP_COLIS'],
        ['/clients/4', 'Clients', 'OP_STOCK'],
        ['/commandes/nouvelle', 'Commandes', 'OP_STOCK'],
        ['/statistiques', 'Statistiques', 'OP_STOCK'],
        ['/reapprovisionnement', 'Réapprovisionnement', 'OP_COLIS'],
    ])('refuses %s and hides its link "%s" to %s', async (path, label, role) => {
        mockApi({ 'GET /auth/me': { body: { ...operator, roles: [role] } } })
        const router = renderApp(path)

        expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeVisible()
        expect(router.state.location.pathname).toBe('/acces-refuse')
        const menu = within(screen.getByRole('navigation', { name: 'Menu principal' }))
        expect(menu.queryByRole('link', { name: label })).not.toBeInTheDocument()
    })

    it('gives administrators the whole menu', async () => {
        mockApi({ 'GET /auth/me': { body: admin } })
        renderApp('/acces-refuse')

        const menu = within(await screen.findByRole('navigation', { name: 'Menu principal' }))
        await waitFor(() => expect(menu.getAllByRole('link')).toHaveLength(13))
    })

    it('hides the headings without any page, shows the current page and the account', async () => {
        const account = { ...operator, firstname: 'Mike', lastname: 'Blue', roles: ['OP_STOCK'] }
        mockApi({
            'GET /auth/me': { body: account },
            'GET /inventaires': { body: { content: [], totalElements: 0, totalPages: 0 } },
        })
        renderApp('/inventaires')

        const menu = within(await screen.findByRole('navigation', { name: 'Menu principal' }))
        expect(await menu.findByText('Gestion des stocks')).toBeVisible()
        expect(menu.queryByText('Administration')).not.toBeInTheDocument()
        expect(menu.queryByText('Gestion des colis')).not.toBeInTheDocument()
        expect(menu.getByRole('link', { current: 'page' })).toHaveTextContent('Inventaires')
        expect(screen.getByText('Mike Blue')).toHaveTextContent('Opérateur stock')
    })

    it('keeps the names of the links in the reduced menu', async () => {
        mockApi({ 'GET /auth/me': { body: operator } })
        renderApp('/acces-refuse')

        const toggle = await screen.findByRole('button', { name: 'Réduire le menu' })
        expect(toggle).toHaveAttribute('aria-expanded', 'true')
        await userEvent.click(toggle)

        expect(screen.getByRole('button', { name: 'Ouvrir le menu' })).toHaveAttribute(
            'aria-expanded',
            'false',
        )
        expect(screen.getByRole('link', { name: 'Commandes' })).toBeInTheDocument()
    })
})
