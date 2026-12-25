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
    {
        role: 'ADMIN',
        account: ADMIN,
        links: ['Accueil', 'Utilisateurs', 'Clients', 'Commandes', 'Stocks', 'Paramètres métier'],
    },
    { role: 'OP_COLIS', account: OP_COLIS, links: ['Accueil', 'Clients', 'Commandes', 'Stocks'] },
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
    await expect(page.getByText('Page 2 sur 2')).toBeVisible()
    await expect(rows.last()).toContainText('Torchon à carreaux')

    // Other tests add empty stocks meanwhile: only the largest quantity is certain
    await page.getByRole('button', { name: 'Quantité' }).click()
    await expect(page.getByText('Page 1 sur 2')).toBeVisible()
    await page.getByRole('button', { name: 'Quantité' }).click()
    await expect(rows.first()).toContainText('Porte-clés vache')
    await page.getByLabel('Rechercher un article').fill('FROMAGE')
    await expect(rows).toHaveCount(2)
    await expect(rows.first()).toContainText('Tasse à fromage')
    await expect(rows.first().getByRole('cell').nth(1)).toHaveText('118')

    await page.getByLabel('Rechercher un article').fill('introuvable')
    await expect(page.getByText('Aucun article trouvé.')).toBeVisible()
})

test('an item is created, found in the stocks, updated and deleted', async ({ page }) => {
    const name = `Article ${Date.now()}`
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Paramètres métier' }).click()
    await page.getByRole('button', { name: 'Créer un article' }).click()
    await page.getByLabel('Nom', { exact: true }).fill(name)
    await page.getByLabel('Poids (g)').fill('250')
    await page.getByLabel('Longueur (mm)').fill('100')
    await page.getByLabel('Largeur (mm)').fill('50')
    await page.getByLabel('Hauteur (mm)').fill('20')
    await page.getByLabel('Points').fill('15')
    await page.getByLabel('Valeur (€)').fill('12,90')
    await page.getByRole('button', { name: 'Enregistrer' }).click()
    await page.getByLabel('Rechercher un article').fill(name)
    const row = page.getByRole('row').filter({ hasText: name })
    await expect(row).toContainText('12,90 €')
    await expect(row.getByRole('cell').nth(3)).toHaveText('100')

    await menu(page).getByRole('link', { name: 'Stocks' }).click()
    await page.getByLabel('Rechercher un article').fill(name)
    await expect(row.getByRole('cell').nth(1)).toHaveText('0')

    await menu(page).getByRole('link', { name: 'Paramètres métier' }).click()
    await page.getByLabel('Rechercher un article').fill(name)
    await page.getByRole('button', { name: `Modifier ${name}` }).click()
    await page.getByLabel('Valeur (€)').fill('9,5')
    await page.getByRole('button', { name: 'Enregistrer' }).click()
    await expect(row).toContainText('9,50 €')

    page.on('dialog', (dialog) => void dialog.accept())
    await page.getByRole('button', { name: `Supprimer ${name}` }).click()
    await expect(page.getByText('Aucun résultat.')).toBeVisible()
})

test('an item still in stock cannot be deleted', async ({ page }) => {
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Paramètres métier' }).click()
    page.on('dialog', (dialog) => void dialog.accept())

    await page.getByRole('button', { name: 'Supprimer Sac isotherme' }).click()

    await expect(page.getByRole('alert')).toContainText('il en reste 42 en stock')
})

test('a customer is created with an address and its history', async ({ page }) => {
    const lastname = `Client${Date.now()}`
    await logIn(page, OP_COLIS)
    await menu(page).getByRole('link', { name: 'Clients' }).click()
    await page.getByRole('button', { name: 'Créer un client' }).click()
    await page.getByLabel('Nom', { exact: true }).fill(lastname)
    await page.getByLabel('Prénom', { exact: true }).fill('Alix')
    await page.getByLabel('Numéro').fill('3 ter')
    await page.getByLabel('Voie').fill('rue des Lilas')
    await page.getByLabel('Rechercher une commune').fill('010')
    await expect(page.getByText('1 résultat(s)')).toBeVisible()
    await page.getByLabel('Commune', { exact: true }).selectOption('01000 Bourg-en-Bresse')
    await page.getByRole('button', { name: 'Enregistrer' }).click()

    await expect(page.getByRole('heading', { name: `Alix ${lastname}` })).toBeVisible()
    await expect(page.getByText('3 ter rue des Lilas, 01000 Bourg-en-Bresse')).toBeVisible()
    await expect(page.getByRole('row').nth(1)).toContainText('Fiche client créée')
    await expect(page.getByRole('row').nth(1)).toContainText(OP_COLIS.email)

    await page.getByRole('link', { name: 'Retour aux clients' }).click()
    await page.getByLabel('Rechercher par nom').fill(lastname)
    await expect(page.locator('tbody tr')).toHaveCount(1)
})

test('customers and orders are hidden from stock operators', async ({ page }) => {
    await logIn(page, OP_STOCK)
    await expect(menu(page)).toBeVisible()

    for (const path of ['/clients/1', '/commandes', '/commandes/nouvelle']) {
        await page.goto(path)
        await expect(page.getByRole('heading', { name: 'Accès refusé' })).toBeVisible()
    }
})

test('an order is refused without enough stock, then created from a customer', async ({ page }) => {
    await logIn(page, OP_COLIS)
    await menu(page).getByRole('link', { name: 'Clients' }).click()
    await page.getByRole('link', { name: 'Ouvrir la fiche de Alix Durand' }).click()
    await page.getByRole('link', { name: 'Créer une commande' }).click()
    await page.getByLabel('Rechercher un article').fill('cloche')
    await page.getByLabel('Ajouter un article').selectOption('Cloche en verre (en stock : 6)')
    await page.getByLabel('Quantité de Cloche en verre').fill('7')
    await page.getByRole('button', { name: 'Enregistrer' }).click()
    await expect(page.getByRole('alert')).toContainText('(demandé 7, disponible 6)')

    await page.getByLabel('Quantité de Cloche en verre').fill('2')
    await expect(page.getByText('Total : 400 points, 84,00 €')).toBeVisible()
    await page.getByRole('button', { name: 'Enregistrer' }).click()

    await expect(page.getByRole('heading', { name: /^Commande \d+$/ })).toBeVisible()
    await expect(page.getByText('En attente', { exact: true })).toBeVisible()
    await expect(page.getByText('Commande créée')).toBeVisible()
    await page.getByRole('link', { name: 'Alix Durand' }).click()
    await expect(page.getByRole('link', { name: /Ouvrir la commande/ })).toHaveCount(1)
})

test('an order is created, packed in another packaging than advised, then shipped', async ({
    page,
}) => {
    await logIn(page, OP_COLIS)
    page.on('dialog', (dialog) => void dialog.accept())
    await menu(page).getByRole('link', { name: 'Commandes' }).click()
    await page.getByRole('link', { name: 'Créer une commande' }).click()
    await page.getByLabel('Rechercher un client').fill('jeanne')
    await page.getByLabel('Client', { exact: true }).selectOption('Jeanne Petit')
    await page.getByLabel('Rechercher un article').fill('tablier')
    await page.getByLabel('Ajouter un article').selectOption('Tablier Digicheese (en stock : 54)')
    await page.getByRole('button', { name: 'Enregistrer' }).click()

    await page.getByRole('button', { name: 'Calculer le conditionnement' }).click()
    await expect(page.getByLabel('Carton moyen (recommandé)')).toBeChecked()
    await expect(page.getByText(/^Petit carton : Article trop grand/)).toBeVisible()
    await page.getByLabel('Grand carton').check()
    await page.getByRole('button', { name: 'Valider le conditionnement' }).click()

    await expect(page.getByText('En préparation', { exact: true })).toBeVisible()
    await expect(page.getByText('960 g', { exact: true })).toBeVisible()
    await expect(page.getByText("7,90 € (Jusqu'à 1 kg)")).toBeVisible()

    await page.getByLabel('Numéro de suivi').fill('E2E-42')
    await page.getByRole('button', { name: 'Expédier la commande' }).click()
    await expect(page.getByText('Expédiée', { exact: true })).toBeVisible()
    await expect(page.getByText('Statut : En préparation → Expédiée')).toBeVisible()
    await page.reload()
    await expect(page.getByLabel('Numéro de suivi')).toHaveValue('E2E-42')

    await menu(page).getByRole('link', { name: 'Stocks' }).click()
    await page.getByLabel('Rechercher un article').fill('tablier')
    await expect(page.getByRole('row').nth(1).getByRole('cell').nth(1)).toHaveText('53')
})

test('an order too large for every packaging stays pending', async ({ page }) => {
    await logIn(page, OP_COLIS)
    await menu(page).getByRole('link', { name: 'Commandes' }).click()
    await page.getByLabel('Rechercher par numéro').fill('martin')
    const row = page.getByRole('row').filter({ hasText: '351,00' })
    await row.getByRole('link', { name: /Ouvrir la commande/ }).click()

    await page.getByRole('button', { name: 'Calculer le conditionnement' }).click()

    await expect(page.getByRole('alert')).toContainText('dépasse les 85 % de remplissage')
    await expect(page.getByText('En attente', { exact: true })).toBeVisible()
})
