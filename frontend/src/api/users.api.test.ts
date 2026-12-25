import { describe, expect, it, vi } from 'vitest'
import { createUser, fetchUsers } from './users.api'

const john = { id: 1, firstname: 'John', lastname: 'Red', email: 'john@example.com' }

function mockResponse(body: unknown, status = 200) {
    const fetchMock = vi.fn<typeof fetch>().mockResolvedValue(Response.json(body, { status }))
    vi.stubGlobal('fetch', fetchMock)
    return fetchMock
}

describe('users api', () => {
    it('reads the users from the French address', async () => {
        const fetchMock = mockResponse([john])

        await expect(fetchUsers()).resolves.toEqual([john])
        expect(fetchMock).toHaveBeenCalledWith('/api/utilisateurs')
    })

    it('rejects an unexpected response', async () => {
        mockResponse([{ id: 'not-a-number' }])

        await expect(fetchUsers()).rejects.toThrow()
    })

    it('posts the user to create', async () => {
        const fetchMock = mockResponse(john)
        const input = {
            firstname: 'John',
            lastname: 'Red',
            email: 'john@example.com',
            password: 'Secret-1',
        }

        await expect(createUser(input)).resolves.toEqual(john)
        expect(fetchMock).toHaveBeenCalledWith(
            '/api/utilisateurs',
            expect.objectContaining({ method: 'POST', body: JSON.stringify(input) }),
        )
    })

    it('reports a refused creation', async () => {
        mockResponse({ message: 'conflict' }, 409)

        await expect(
            createUser({
                firstname: 'J',
                lastname: 'R',
                email: 'j@example.com',
                password: 'Secret-1',
            }),
        ).rejects.toThrow('Erreur lors de la création')
    })
})
