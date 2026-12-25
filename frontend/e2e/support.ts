import { expect } from '@playwright/test'
import type { APIRequestContext, Page } from '@playwright/test'

// Demo accounts of the dev profile
export const ADMIN = { email: 'john@test.com', password: 'T@1234' }
export const OP_COLIS = { email: 'anna@test.com', password: 'T2@abcd' }
export const OP_STOCK = { email: 'mike@test.com', password: 'T3@xyz' }

export async function logIn(page: Page, { email, password }: typeof ADMIN) {
    await page.goto('/')
    await page.getByLabel('Adresse de messagerie').fill(email)
    await page.getByLabel('Mot de passe').fill(password)
    await page.getByLabel('Mot de passe').press('Enter')
}

export const confirm = (page: Page) =>
    page.getByRole('dialog').getByRole('button', { name: 'Continuer' }).click()

export const menu = (page: Page) => page.getByRole('navigation', { name: 'Menu principal' })

// The only email received by an address in the test mailbox
export async function findEmail(request: APIRequestContext, recipient: string) {
    const api = `${process.env.E2E_MAILBOX_URL}/api/v1`
    const search = await request.get(`${api}/search`, { params: { query: `to:${recipient}` } })
    const { messages } = (await search.json()) as { messages: { ID: string }[] }
    expect(messages).toHaveLength(1)
    const email = await request.get(`${api}/message/${messages[0].ID}`)
    return (await email.json()) as { Subject: string; Text: string }
}

// Finds an element in a field whose results open below
export async function pick(page: Page, label: string, search: string, option: RegExp | string) {
    await page.getByRole('combobox', { name: label }).fill(search)
    await page.getByRole('option', { name: option }).click()
}

// The history of a record is folded
export const openHistory = (page: Page) => page.getByText('Historique', { exact: true }).click()
