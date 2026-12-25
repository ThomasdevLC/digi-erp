import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { useAuthStore } from '@/store/auth.store'
import { admin, mockApi, operator, renderApp } from '@/test/render-app'

async function submitLogin() {
    await userEvent.type(await screen.findByLabelText('Email'), 'john@example.com')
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

        expect(await screen.findByRole('heading', { name: 'Utilisateurs' })).toBeInTheDocument()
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

        await screen.findByRole('heading', { name: 'Accueil Digicheese' })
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

    it('gives administrators the whole menu', async () => {
        mockApi({ 'GET /auth/me': { body: admin } })
        renderApp('/')

        await waitFor(() => expect(screen.getAllByRole('link')).toHaveLength(10))
    })
})
