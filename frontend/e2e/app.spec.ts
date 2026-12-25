import { readFile } from 'node:fs/promises'
import { expect, test } from '@playwright/test'
import {
    ADMIN,
    confirm,
    findEmail,
    logIn,
    menu,
    OP_COLIS,
    OP_STOCK,
    openHistory,
    pick,
} from './support'

for (const { role, account, links } of [
    {
        role: 'ADMIN',
        account: ADMIN,
        links: [
            'Tableau de bord',
            'Utilisateurs',
            'Rôles',
            'Catalogue',
            'Conditionnement',
            'Paramètres métier',
            'Indicateurs',
            'Clients',
            'Commandes',
            'Statistiques',
            'Stocks',
            'Inventaires',
            'Réapprovisionnement',
        ],
    },
    {
        role: 'OP_COLIS',
        account: OP_COLIS,
        links: ['Tableau de bord', 'Clients', 'Commandes', 'Statistiques', 'Stocks'],
    },
    {
        role: 'OP_STOCK',
        account: OP_STOCK,
        links: ['Tableau de bord', 'Stocks', 'Inventaires', 'Réapprovisionnement'],
    },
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
    await page.getByLabel('Opérateur colis').check()
    await page.getByRole('button', { name: 'Valider' }).click()
    const row = page.getByRole('row').filter({ hasText: account.email })
    await expect(row).toContainText('Actif')

    const userPage = await (await browser.newContext()).newPage()
    await logIn(userPage, account)
    await expect(menu(userPage)).toBeVisible()

    await page.getByRole('button', { name: `Désactiver ${account.email}` }).click()
    await confirm(page)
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
    await confirm(page)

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
    await menu(page).getByRole('link', { name: 'Catalogue' }).click()
    await page.getByRole('button', { name: 'Ajouter un article' }).click()
    await page.getByLabel('Nom', { exact: true }).fill(name)
    await page.getByLabel('Poids (g)').fill('250')
    await page.getByLabel('Longueur (mm)').fill('100')
    await page.getByLabel('Largeur (mm)').fill('50')
    await page.getByLabel('Hauteur (mm)').fill('20')
    await page.getByLabel('Points', { exact: true }).fill('15')
    await page.getByLabel('Valeur (€)').fill('12,90')
    await page.getByRole('button', { name: 'Valider' }).click()
    await page.getByLabel('Rechercher un article').fill(name)
    const row = page.getByRole('row').filter({ hasText: name })
    await expect(row).toContainText('12,90 €')
    await expect(row.getByRole('cell').nth(3)).toHaveText('100')

    await menu(page).getByRole('link', { name: 'Stocks' }).click()
    await page.getByLabel('Rechercher un article').fill(name)
    await expect(row.getByRole('cell').nth(1)).toHaveText('0 Rupture')

    await menu(page).getByRole('link', { name: 'Catalogue' }).click()
    await page.getByLabel('Rechercher un article').fill(name)
    await page.getByRole('button', { name: `Modifier ${name}` }).click()
    await page.getByLabel('Valeur (€)').fill('9,5')
    await page.getByRole('button', { name: 'Valider' }).click()
    await expect(row).toContainText('9,50 €')

    await page.getByRole('button', { name: `Supprimer ${name}` }).click()
    await confirm(page)
    await expect(page.getByText('Aucun résultat.')).toBeVisible()
})

test('a role is created, renamed and deleted, unlike the system roles', async ({ page }) => {
    const name = `Rôle ${Date.now()}`
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Rôles' }).click()
    await expect(page.getByRole('row').filter({ hasText: 'Rôle système' })).toHaveCount(3)

    await page.getByRole('button', { name: 'Ajouter un rôle' }).click()
    await page.getByLabel('Libellé du rôle').fill('ADMIN')
    await page.getByRole('button', { name: 'Valider' }).click()
    await expect(page.getByRole('dialog').getByRole('alert')).toContainText('existe déjà')
    await page.getByLabel('Libellé du rôle').fill(name)
    await page.getByRole('button', { name: 'Valider' }).click()
    await expect(page.getByRole('dialog')).toHaveCount(0)

    await page.getByRole('button', { name: `Modifier ${name}` }).click()
    await page.getByLabel('Libellé du rôle').fill(`${name} bis`)
    await page.getByRole('button', { name: 'Valider' }).click()
    const row = page.getByRole('row').filter({ hasText: `${name} bis` })
    await expect(row).toContainText('0 utilisateur')

    await row.getByRole('button', { name: /^Supprimer/ }).click()
    await confirm(page)
    await expect(row).toHaveCount(0)
})

test('a confirmation is dismissed with Escape, which gives the focus back', async ({ page }) => {
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Catalogue' }).click()
    const button = page.getByRole('button', { name: 'Supprimer Sac isotherme' })
    await button.click()
    await expect(page.getByRole('dialog').getByRole('button', { name: 'Revenir' })).toBeFocused()

    await page.keyboard.press('Escape')

    await expect(page.getByRole('dialog')).toHaveCount(0)
    await expect(button).toBeFocused()
    await expect(page.getByRole('alert')).toHaveCount(0)
})

test('the dashboard shows each role its own figures', async ({ page }) => {
    const refused: string[] = []
    page.on('response', (response) => {
        if (response.status() === 403) refused.push(response.url())
    })
    const card = (name: string) => page.getByRole('region', { name })

    await logIn(page, ADMIN)
    await expect(card('En préparation')).toContainText('Délai moyen')
    await expect(card('Alertes stock')).toContainText(/[1-9]/)
    await expect(card('Commandes récentes').getByRole('link', { name: /Ouvrir/ })).toHaveCount(5)
    await page.getByRole('button', { name: 'Se déconnecter' }).click()

    await logIn(page, OP_COLIS)
    await expect(card('Commandes du jour')).toContainText('hier')
    await expect(card('Alertes stock')).toHaveCount(0)
    await page.getByRole('button', { name: 'Se déconnecter' }).click()

    await logIn(page, OP_STOCK)
    await expect(card('Articles à réapprovisionner')).toContainText('Livre de recettes')
    await expect(card('Commandes récentes')).toHaveCount(0)
    expect(refused).toEqual([])
})

test('an item still in stock cannot be deleted', async ({ page }) => {
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Catalogue' }).click()

    await page.getByRole('button', { name: 'Supprimer Sac isotherme' }).click()
    await confirm(page)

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
    await page.getByRole('combobox', { name: 'Commune' }).fill('010')
    await expect(page.getByText('1 résultat(s)')).toBeVisible()
    await page.getByRole('option', { name: '01000 Bourg-en-Bresse' }).click()
    await page.getByRole('button', { name: 'Valider' }).click()

    await expect(page.getByRole('heading', { name: `Alix ${lastname}` })).toBeVisible()
    await expect(page.getByText('3 ter rue des Lilas, 01000 Bourg-en-Bresse')).toBeVisible()
    await openHistory(page)
    await expect(page.getByRole('row').nth(1)).toContainText('Fiche client créée')
    await expect(page.getByRole('row').nth(1)).toContainText(OP_COLIS.email)

    await page.getByRole('link', { name: 'Retour aux clients' }).click()
    await page.getByLabel('Rechercher par nom').fill(lastname)
    await expect(page.locator('tbody tr')).toHaveCount(1)
})

test('a repeated Escape never loses what was typed', async ({ page }) => {
    await logIn(page, OP_COLIS)
    await menu(page).getByRole('link', { name: 'Clients' }).click()
    await page.getByRole('button', { name: 'Créer un client' }).click()
    await page.getByLabel('Nom', { exact: true }).fill('Durand')

    // Opens the question, closes it, then opens it again
    for (const dialogs of [2, 1, 2, 1]) {
        await page.keyboard.press('Escape')
        await expect(page.getByRole('dialog')).toHaveCount(dialogs)
    }

    await expect(page.getByLabel('Nom', { exact: true })).toHaveValue('Durand')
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
    await pick(page, 'Ajouter un article', 'cloche', /^Cloche en verre 6 en stock/)
    await page.getByLabel('Quantité de Cloche en verre').fill('7')
    await page.getByRole('button', { name: 'Enregistrer' }).click()
    await expect(page.getByRole('alert')).toContainText('(demandé 7, disponible 6)')

    await page.getByLabel('Quantité de Cloche en verre').fill('2')
    await expect(page.getByText('400 points, 84,00 €')).toBeVisible()
    await page.getByRole('button', { name: 'Enregistrer' }).click()

    await expect(page.getByRole('heading', { name: /^Commande \d+$/ })).toBeVisible()
    await expect(page.getByText('En attente', { exact: true })).toBeVisible()
    await openHistory(page)
    await expect(page.getByText('Commande créée')).toBeVisible()
    await page.getByRole('link', { name: 'Alix Durand' }).click()
    await expect(page.getByRole('link', { name: /Ouvrir la commande/ })).toHaveCount(1)
})

test('an order is created, packed in another packaging than advised, then shipped', async ({
    page,
}) => {
    await logIn(page, OP_COLIS)
    await menu(page).getByRole('link', { name: 'Commandes' }).click()
    await page.getByRole('link', { name: 'Créer une commande' }).click()
    await pick(page, 'Client', 'jeanne', /^Jeanne Petit/)
    await pick(page, 'Ajouter un article', 'tablier', /^Tablier Digicheese 54 en stock/)
    await page.getByRole('button', { name: 'Enregistrer' }).click()

    await page.getByRole('button', { name: 'Calculer le conditionnement' }).click()
    await expect(page.getByLabel('Carton moyen (recommandé)')).toBeChecked()
    await expect(page.getByText(/^Petit carton : Article trop grand/)).toBeVisible()
    await page.getByLabel('Grand carton').check()
    await page.getByRole('button', { name: 'Valider le conditionnement' }).click()
    await confirm(page)

    await expect(page.getByText('En préparation', { exact: true })).toBeVisible()
    await expect(page.getByText('960 g', { exact: true })).toBeVisible()
    await expect(page.getByText("7,90 € (Jusqu'à 1 kg)")).toBeVisible()

    await page.getByRole('button', { name: 'Expédier la commande' }).click()
    await page.getByRole('dialog').getByLabel('Numéro de suivi').fill('E2E-42')
    await page.getByRole('button', { name: 'Confirmer l’expédition' }).click()
    await expect(page.getByText('Expédiée', { exact: true })).toBeVisible()
    await openHistory(page)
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

test('a stock is corrected, its movement is recorded and its report downloaded', async ({
    page,
}) => {
    await logIn(page, OP_STOCK)
    await menu(page).getByRole('link', { name: 'Stocks' }).click()
    await page.getByLabel('Rechercher un article').fill('couteau')
    await page.getByRole('link', { name: 'Couteau à fromage' }).click()

    await page.getByLabel('Nouvelle quantité').fill('90')
    await page.getByLabel('Motif').selectOption('Casse ou perte')
    await page.getByRole('button', { name: 'Corriger le stock' }).click()
    await expect(page.getByRole('alert')).toContainText('ne peut pas augmenter le stock')

    await page.getByLabel('Nouvelle quantité').fill('77')
    await page.getByLabel('Commentaire (facultatif)').fill('Lames abîmées')
    await page.getByRole('button', { name: 'Corriger le stock' }).click()
    await expect(page.getByText('Stock corrigé.')).toBeVisible()
    await expect(page.getByRole('definition')).toHaveText('77')
    await expect(page.getByText('Casse ou perte : 80 → 77. Lames abîmées')).toBeVisible()

    await page.getByRole('link', { name: 'Retour aux stocks' }).click()
    const downloading = page.waitForEvent('download')
    await page.getByRole('button', { name: 'État des stocks (PDF)' }).click()
    const file = await downloading
    expect(file.suggestedFilename()).toMatch(/^etat-des-stocks-\d{4}-\d{2}-\d{2}\.pdf$/)
    expect(file.url()).toMatch(/^blob:/)
    const content = await readFile(await file.path())
    expect(content.subarray(0, 5).toString()).toBe('%PDF-')
})

test('an inventory changes the counted items only and keeps the typing after a conflict', async ({
    page,
    browser,
}) => {
    await logIn(page, OP_STOCK)
    await menu(page).getByRole('link', { name: 'Inventaires' }).click()
    await expect(page.getByText('Inventaire partiel de démonstration')).toBeVisible()
    await page.getByRole('link', { name: 'Saisir un inventaire' }).click()
    await page.getByLabel('Commentaire (facultatif)').fill('Rayon du fond')
    await page.getByRole('textbox', { name: 'Quantité comptée de Planche à découper' }).fill('30')
    await page.getByRole('textbox', { name: 'Quantité comptée de Plateau en ardoise' }).fill('18')

    // Somebody else corrects one of the stocks meanwhile
    const other = await browser.newPage()
    await logIn(other, ADMIN)
    await menu(other).getByRole('link', { name: 'Stocks' }).click()
    await other.getByLabel('Rechercher un article').fill('ardoise')
    await other.getByRole('link', { name: 'Plateau en ardoise' }).click()
    await other.getByLabel('Nouvelle quantité').fill('20')
    await other.getByLabel('Motif').selectOption('Réception')
    await other.getByRole('button', { name: 'Corriger le stock' }).click()
    await expect(other.getByText('Stock corrigé.')).toBeVisible()
    await other.close()

    await page.getByRole('button', { name: 'Enregistrer l’inventaire' }).click()
    await confirm(page)
    await expect(page.getByRole('alert')).toContainText("rien n'a été enregistré")
    await expect(page.getByText('Le stock est passé de 18 à 20 depuis la saisie')).toBeVisible()
    await page.reload()
    await expect(
        page.getByRole('textbox', { name: 'Quantité comptée de Planche à découper' }),
    ).toHaveValue('30')
    await page.getByRole('textbox', { name: 'Quantité comptée de Plateau en ardoise' }).fill('19')
    await page.getByRole('button', { name: 'Enregistrer l’inventaire' }).click()
    await confirm(page)

    await expect(page.getByRole('heading', { name: /^Inventaire \d+$/ })).toBeVisible()
    await expect(page.getByText('Rayon du fond')).toBeVisible()
    await expect(page.getByRole('row', { name: 'Planche à découper 34 30 -4' })).toBeVisible()
    await expect(page.getByRole('row', { name: 'Plateau en ardoise 20 19 -1' })).toBeVisible()
    await expect(page.getByRole('row')).toHaveCount(3)

    await menu(page).getByRole('link', { name: 'Stocks' }).click()
    await page.getByLabel('Rechercher un article').fill('planche')
    await expect(page.getByRole('row').nth(1).getByRole('cell').nth(1)).toHaveText('30')
})

test('the administrator reads the indicators of a period', async ({ page }) => {
    await logIn(page, ADMIN)
    await menu(page).getByRole('link', { name: 'Indicateurs' }).click()
    const activity = page.getByRole('region', { name: 'Activité' })
    // The demo data hold an order shipped today
    await expect(activity.getByRole('table', { name: 'Articles les plus expédiés' })).toBeVisible()
    await expect(page.getByRole('region', { name: 'État actuel' })).toContainText(
        'Livre de recettes',
    )

    await activity.getByLabel('Du').fill('2020-01-31')
    await activity.getByLabel('Au (inclus)').fill('2020-01-01')
    await activity.getByRole('button', { name: 'Afficher' }).click()
    await expect(activity).toContainText('ne peut pas être avant la date de début')

    await activity.getByLabel('Du').fill('2020-01-01')
    await activity.getByLabel('Au (inclus)').fill('2020-01-31')
    await activity.getByRole('button', { name: 'Afficher' }).click()
    await expect(activity.getByText('Aucune expédition')).toBeVisible()
    await expect(activity.getByRole('table')).toHaveCount(0)
})

test('the replenishment message is previewed, downloaded and sent to the test mailbox', async ({
    page,
    request,
}) => {
    const recipient = `achats-${Date.now()}@example.com`
    await logIn(page, OP_STOCK)
    await menu(page).getByRole('link', { name: 'Réapprovisionnement' }).click()
    const preview = page.getByRole('figure', { name: 'Aperçu du message' })
    await expect(preview).toContainText('- Livre de recettes')
    await expect(preview).toContainText('- Set à raclette : 9 en stock')

    const downloading = page.waitForEvent('download')
    await page.getByRole('button', { name: 'Télécharger le message (texte)' }).click()
    expect(await readFile(await (await downloading).path(), 'utf8')).toContain('Livre de recettes')

    await page.getByLabel('Adresse email du destinataire').fill('achats')
    await page.getByRole('button', { name: 'Envoyer' }).click()
    await expect(page.getByText("L'email est mal formé")).toBeVisible()
    await page.getByLabel('Adresse email du destinataire').fill(recipient)
    await page.getByRole('button', { name: 'Envoyer' }).click()
    await expect(page.getByText('Email envoyé.')).toBeVisible()
    expect((await findEmail(request, recipient)).Text).toContain('- Livre de recettes')
})
