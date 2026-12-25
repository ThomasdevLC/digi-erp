import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createUser } from '@/api/users.api'
import { useUIStore } from '@/store/ui.store'
import { UserForm } from './UserForm'

vi.mock('@/api/users.api')

function renderForm() {
    render(
        <QueryClientProvider client={new QueryClient()}>
            <UserForm />
        </QueryClientProvider>,
    )
}

describe('UserForm', () => {
    beforeEach(() => {
        useUIStore.setState({ isCreateUserModalOpen: true })
    })

    it('shows the validation messages and sends nothing when empty', async () => {
        renderForm()

        await userEvent.click(screen.getByRole('button', { name: 'Créer' }))

        expect(await screen.findByText('Le prénom est requis')).toBeInTheDocument()
        expect(screen.getByText('Email invalide')).toBeInTheDocument()
        expect(createUser).not.toHaveBeenCalled()
    })

    it('creates the user then closes the dialog', async () => {
        const input = {
            firstname: 'John',
            lastname: 'Red',
            email: 'john@example.com',
            password: 'Secret-1',
        }
        vi.mocked(createUser).mockResolvedValue({ id: 1, ...input })
        renderForm()

        await userEvent.type(screen.getByPlaceholderText('Prénom'), input.firstname)
        await userEvent.type(screen.getByPlaceholderText('Nom'), input.lastname)
        await userEvent.type(screen.getByPlaceholderText('Email'), input.email)
        await userEvent.type(screen.getByPlaceholderText('Mot de passe'), input.password)
        await userEvent.click(screen.getByRole('button', { name: 'Créer' }))

        await waitFor(() => expect(useUIStore.getState().isCreateUserModalOpen).toBe(false))
        expect(vi.mocked(createUser).mock.calls[0][0]).toEqual(input)
    })
})
