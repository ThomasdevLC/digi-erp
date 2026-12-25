import { expect, test } from '@playwright/test'

const john = { id: 1, firstname: 'John', lastname: 'Red', email: 'john@example.com' }

test('shows the home page', async ({ page }) => {
    await page.goto('/')

    await expect(page.getByRole('heading', { name: 'Accueil Digicheese' })).toBeVisible()
})

test('lists the users returned by the API and opens the creation form', async ({ page }) => {
    await page.route('**/api/utilisateurs', (route) => route.fulfill({ json: [john] }))

    await page.goto('/users')

    await expect(page.getByText('John Red — john@example.com')).toBeVisible()
    await page.getByRole('button', { name: '+ Créer un utilisateur' }).click()
    await expect(page.getByRole('dialog')).toBeVisible()
})
