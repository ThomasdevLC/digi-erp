import { QueryClientProvider } from '@tanstack/react-query'
import { createMemoryHistory, RouterProvider } from '@tanstack/react-router'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { onTestFinished, vi } from 'vitest'
import { createQueryClient } from '@/lib/query-client'
import { createAppRouter, watchSession } from '@/router'
import { useAuthStore } from '@/store/auth.store'

type Reply = { status?: number; body?: unknown } | ((request: Request) => Reply)

export const admin = {
    id: 1,
    firstname: 'John',
    lastname: 'Red',
    email: 'john@example.com',
    active: true,
    roles: ['ADMIN'],
}
export const operator = { ...admin, id: 2, email: 'anna@example.com', roles: ['OP_COLIS'] }

export const address = {
    streetNumber: '1',
    streetName: 'rue A',
    addition1: null,
    addition2: null,
    addition3: null,
    townName: 'Bourg',
    postalCode: '01000',
}

// The reply of a list which holds on a single page
export const pageOf = (...content: unknown[]) => ({
    body: { content, totalElements: content.length, totalPages: 1 },
})

// Answers the API calls from "METHOD /path", and returns the requests received.
export function mockApi(replies: Record<string, Reply>) {
    const requests: Request[] = []
    vi.stubGlobal('fetch', async (url: string, init?: RequestInit) => {
        const request = new Request(new URL(url, 'http://localhost'), init)
        requests.push(request.clone())
        const { pathname } = new URL(request.url)
        let reply = replies[`${request.method} ${pathname.replace('/api', '')}`]
        while (typeof reply === 'function') reply = reply(request)
        if (!reply) throw new Error(`Unexpected call: ${request.method} ${pathname}`)
        const { status = 200, body } = reply
        return new Response(body === undefined ? null : JSON.stringify(body), { status })
    })
    return requests
}

export function renderApp(path: string, { token = 'jwt' }: { token?: string | null } = {}) {
    useAuthStore.setState({ token, sessionExpired: false })
    const queryClient = createQueryClient()
    const history = createMemoryHistory({ initialEntries: [path] })
    const router = createAppRouter(queryClient, history)
    onTestFinished(watchSession(router, queryClient))
    render(
        <QueryClientProvider client={queryClient}>
            <RouterProvider router={router} />
        </QueryClientProvider>,
    )
    return router
}

export const card = async (name: string) => within(await screen.findByRole('region', { name }))

export async function answerDialog(answer: 'Continuer' | 'Revenir' | 'Fermer') {
    const dialog = within(await screen.findByRole('dialog'))
    await userEvent.click(dialog.getByRole('button', { name: answer }))
}
