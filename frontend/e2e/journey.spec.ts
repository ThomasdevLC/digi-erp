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

test('from the reference data to the indicators, through every role', async ({ page, request }) => {
    const id = Date.now()
    const item = `Pin’s ${id}`
    const packaging = `Pochette ${id}`
    const email = `client-${id}@example.com`
    const logOut = () => page.getByRole('button', { name: 'Se déconnecter' }).click()
    const create = async (button: string, fields: Record<string, string>) => {
        await page.getByRole('button', { name: button }).click()
        for (const [label, value] of Object.entries(fields)) {
            await page.getByLabel(label, { exact: true }).fill(value)
        }
        await page.getByRole('button', { name: 'Valider' }).click()
        await expect(page.getByRole('dialog')).toHaveCount(0)
    }

    await test.step('the administrator creates an item and a packaging', async () => {
        await logIn(page, ADMIN)
        await menu(page).getByRole('link', { name: 'Catalogue' }).click()
        await create('Ajouter un article', {
            Nom: item,
            'Poids (g)': '5',
            'Longueur (mm)': '40',
            'Largeur (mm)': '20',
            'Hauteur (mm)': '10',
            Points: '3',
            'Valeur (€)': '1,50',
        })
        await menu(page).getByRole('link', { name: 'Conditionnement' }).click()
        // Too small for the items of the other tests, which run at the same time
        await create('Ajouter un emballage', {
            Nom: packaging,
            'Poids à vide (g)': '20',
            'Longueur intérieure (mm)': '100',
            'Largeur intérieure (mm)': '50',
            'Hauteur intérieure (mm)': '40',
        })
        await expect(page.getByText(packaging)).toBeVisible()
        await logOut()
    })

    await test.step('the stock operator receives the item', async () => {
        await logIn(page, OP_STOCK)
        await menu(page).getByRole('link', { name: 'Stocks' }).click()
        await page.getByLabel('Rechercher un article').fill(item)
        await page.getByRole('link', { name: item }).click()
        await page.getByLabel('Nouvelle quantité').fill('25')
        await page.getByLabel('Motif').selectOption('Réception')
        await page.getByRole('button', { name: 'Corriger le stock' }).click()
        await expect(page.getByText('Stock corrigé.')).toBeVisible()
        await logOut()
    })

    await test.step('the parcel operator creates the customer and the order', async () => {
        await logIn(page, OP_COLIS)
        await menu(page).getByRole('link', { name: 'Clients' }).click()
        await page.getByRole('button', { name: 'Créer un client' }).click()
        await page.getByLabel('Nom', { exact: true }).fill(`Recette${id}`)
        await page.getByLabel('Prénom', { exact: true }).fill('Zoé')
        await page.getByLabel('Email (facultatif)').fill(email)
        await page.getByLabel('Numéro').fill('8')
        await page.getByLabel('Voie').fill('place du Marché')
        await pick(page, 'Commune', '010', '01000 Bourg-en-Bresse')
        await page.getByRole('button', { name: 'Valider' }).click()
        await page.getByRole('link', { name: 'Créer une commande' }).click()
        await pick(page, 'Ajouter un article', item, `${item} 25 en stock · 3 points`)
        await page.getByLabel(`Quantité de ${item}`).fill('10')
        await page.getByRole('button', { name: 'Enregistrer' }).click()
        await expect(page.getByText('En attente', { exact: true })).toBeVisible()
    })

    await test.step('packs, ships and notifies the customer', async () => {
        await page.getByRole('button', { name: 'Calculer le conditionnement' }).click()
        await expect(page.getByLabel(`${packaging} (recommandé)`)).toBeChecked()
        await page.getByRole('button', { name: 'Valider le conditionnement' }).click()
        await confirm(page)
        await expect(page.getByText('70 g', { exact: true })).toBeVisible()

        const downloading = page.waitForEvent('download')
        await page.getByRole('button', { name: 'Bon de préparation (PDF)' }).click()
        expect((await downloading).suggestedFilename()).toMatch(/^bon-de-preparation-commande-/)

        await page.getByRole('button', { name: 'Expédier la commande' }).click()
        await page.getByRole('dialog').getByLabel('Numéro de suivi').fill('RECETTE-1')
        await page.getByRole('button', { name: 'Confirmer l’expédition' }).click()
        await page.getByRole('button', { name: 'Aperçu de l’avis d’expédition' }).click()
        await expect(page.getByRole('figure')).toContainText('Numéro de suivi : RECETTE-1')
        await page.getByRole('button', { name: `Envoyer à ${email}` }).click()
        await expect(page.getByText('Email envoyé.')).toBeVisible()
        await page.getByRole('button', { name: 'Revenir' }).click()
        await openHistory(page)
        await expect(page.getByText("Email envoyé : avis d'expédition")).toBeVisible()

        const received = await findEmail(request, email)
        expect(received.Subject).toMatch(/^Expédition de votre commande n° \d+$/)
        expect(received.Text).toContain(`- 10 × ${item}`)
        expect(received.Text).toContain('Numéro de suivi : RECETTE-1')

        await menu(page).getByRole('link', { name: 'Statistiques' }).click()
        await expect(page.getByRole('row', { name: `${packaging} 1` })).toBeVisible()
        await logOut()
    })

    await test.step('the administrator finds the order in the indicators', async () => {
        await logIn(page, ADMIN)
        await menu(page).getByRole('link', { name: 'Indicateurs' }).click()
        await expect(page.getByRole('row', { name: `${item} 10` })).toBeVisible()
        await menu(page).getByRole('link', { name: 'Stocks' }).click()
        await page.getByLabel('Rechercher un article').fill(item)
        await expect(page.getByRole('row').nth(1).getByRole('cell').nth(1)).toHaveText('15')
    })
})
