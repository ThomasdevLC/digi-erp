import { expect, test } from '@playwright/test'

// The production image without the dev profile, on its own empty database
test('starts with its first administrator only, without documentation nor emails', async ({
    playwright,
}) => {
    const api = await playwright.request.newContext({ baseURL: process.env.E2E_PRODUCTION_URL })
    const credentials = {
        email: process.env.E2E_ADMIN_EMAIL,
        password: process.env.E2E_ADMIN_PASSWORD,
    }
    await expect(async () => {
        expect((await api.get('/auth/me')).status()).toBe(401)
    }).toPass({ timeout: 25_000 })

    const { token } = await (await api.post('/auth/login', { data: credentials })).json()
    const headers = { Authorization: `Bearer ${token}` }
    const get = async (path: string) => (await api.get(path, { headers })).json()
    const post = async (path: string, data: object) => {
        const response = await api.post(path, { headers, data })
        expect(response.status()).toBe(201)
        return response.json()
    }

    expect(await get('/utilisateurs')).toHaveLength(1)
    for (const path of ['/articles', '/emballages', '/communes', '/clients', '/commandes']) {
        expect(await get(path), path).toMatchObject({ totalElements: 0 })
    }
    for (const path of ['/v3/api-docs', '/swagger-ui/index.html']) {
        expect((await api.get(path, { headers })).status(), path).toBe(404)
    }
    const demo = await api.post('/auth/login', {
        data: { email: 'john@test.com', password: 'T@1234' },
    })
    expect(demo.status()).toBe(401)

    const town = await post('/communes', { name: 'Nantes', postalCode: '44000' })
    const sizes = { weightGrams: 1, lengthMm: 1, widthMm: 1, heightMm: 1 }
    const item = await post('/articles', { name: 'Tasse', ...sizes, points: 1, valueCents: 1 })
    const { content: stocks } = await get('/stocks')
    await api.put(`/stocks/${stocks[0].id}/quantite`, {
        headers,
        data: { expectedQuantity: 0, quantity: 1, reason: 'RECEPTION' },
    })
    const customer = await post('/clients', {
        lastname: 'Durand',
        firstname: 'Zoé',
        email: 'zoe@example.com',
        addresses: [{ streetNumber: '1', streetName: 'rue A', townId: town.id }],
    })
    const order = await post('/commandes', {
        customerId: customer.id,
        addressId: customer.addresses[0].id,
        lines: [{ itemId: item.id, quantity: 1 }],
    })
    const message = `/commandes/${order.id}/communications/confirmation`
    expect(await get(message)).toMatchObject({
        unavailableReason: "L'envoi d'emails est désactivé",
    })
    const sending = await api.post(`${message}/envoi`, { headers })
    expect(sending.status()).toBe(503)
    expect(await sending.json()).toMatchObject({ message: "L'envoi d'emails est désactivé" })
    await api.dispose()
})
