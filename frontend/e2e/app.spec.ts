import { expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'

// Demo accounts of the dev profile
const ADMIN = { email: 'john@test.com', password: 'T@1234' }
const OP_COLIS = { email: 'anna@test.com', password: 'T2@abcd' }
const OP_STOCK = { email: 'mike@test.com', password: 'T3@xyz' }

async function logIn(page: Page, { email, password }: typeof ADMIN) {
    await page.goto('/')
    await page.getByLabel('Email').fill(email)
    await page.getByLabel('Mot de passe').fill(password)
    await page.getByLabel('Mot de passe').press('Enter')
}

const menu = (page: Page) => page.getByRole('navigation', { name: 'Menu principal' })

for (const { role, account, links } of [
    { role: 'ADMIN', account: ADMIN, links: ['Accueil', 'Utilisateurs', 'Stocks'] },
    { role: 'OP_COLIS', account: OP_COLIS, links: ['Accueil', 'Stocks'] },
    { role: 'OP_STOCK', account: OP_STOCK, links: ['Accueil', 'Stocks'] },
]) {
    test(`${role} logs in, keeps the session after a reload and logs out`, async ({ page }) => {
        await logIn(page, account)
        await expect(menu(page).getByRole('link')).toHaveText(links)

        await page.reload()
        await expect(menu(page).getByRole('link')).toHaveText(links)

        await page.getByRole('button', { name: 'Se déconnecter' }).click()
        await expect(page.getByRole('heading', { name: 'Connexion' })).toBeVisible()
        await page.goto('/stocks')
        await expect(page.getByRole('heading', { name: 'Connexion' })).toBeVisible()
    })
}

test('refuses wrong credentials', async ({ page }) => {
    await logIn(page, { ...ADMIN, password: 'Wrong-1!' })

    await expect(page.getByRole('alert')).toHaveText('Identifiants invalides')
})

test('refuses the accounts page to an operator', async ({ page }) => {
    await logIn(page, OP_STOCK)
    await expect(menu(page)).toBeVisible()

    await page.goto('/utilisateurs')

    await expect(page.getByRole('heading', { name: 'Accès refusé' })).toBeVisible()
})

test('an account is created, then disabled while in use', async ({ page, browser }) => {
    const account = { email: `e2e-${Date.now()}@example.com`, password: 'Secret-1' }
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Utilisateurs' }).click()
    await page.getByRole('button', { name: 'Créer un utilisateur' }).click()
    await page.getByLabel('Prénom').fill('Eve')
    await page.getByLabel('Nom', { exact: true }).fill('Test')
    await page.getByLabel('Email').fill(account.email.toUpperCase())
    await page.getByLabel('Mot de passe').fill(account.password)
    await page.getByLabel('OP_COLIS').check()
    await page.getByRole('button', { name: 'Enregistrer' }).click()
    const row = page.getByRole('row').filter({ hasText: account.email })
    await expect(row).toContainText('Actif')

    const userPage = await (await browser.newContext()).newPage()
    await logIn(userPage, account)
    await expect(menu(userPage)).toBeVisible()

    await page.getByRole('button', { name: `Désactiver ${account.email}` }).click()
    await expect(row).toContainText('Désactivé')

    await menu(userPage).getByRole('link', { name: 'Stocks' }).click()
    await expect(userPage.getByRole('heading', { name: 'Connexion' })).toBeVisible()
    await logIn(userPage, account)
    await expect(userPage.getByRole('alert')).toHaveText('Identifiants invalides')
})

test('the last administrator cannot be disabled', async ({ page }) => {
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Utilisateurs' }).click()

    await page.getByRole('button', { name: `Désactiver ${ADMIN.email}` }).click()

    await expect(page.getByRole('alert')).toContainText('dernier administrateur actif')
})

test('stocks are searched, sorted and paginated', async ({ page }) => {
    await logIn(page, OP_STOCK)
    await menu(page).getByRole('link', { name: 'Stocks' }).click()
    const rows = page.locator('tbody tr')
    await expect(rows).toHaveCount(10)

    await page.getByRole('button', { name: 'Page suivante' }).click()
    await expect(rows).toHaveCount(2)

    await page.getByRole('button', { name: 'Quantité' }).click()
    await expect(rows.first()).toContainText('Livre de recettes')
    await page.getByLabel('Rechercher un article').fill('FROMAGE')
    await expect(rows).toHaveCount(2)
    await expect(rows.first()).toContainText('Couteau à fromage')
    await expect(rows.first().getByRole('cell').nth(1)).toHaveText('80')

    await page.getByLabel('Rechercher un article').fill('introuvable')
    await expect(page.getByText('Aucun article trouvé.')).toBeVisible()
})
