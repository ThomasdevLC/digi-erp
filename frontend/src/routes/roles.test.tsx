import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { admin, answerDialog, mockApi, operator, renderApp } from '@/test/render-app'

const role = (id: number, roleLabel: string) => ({ id, roleLabel })
const roles = [role(1, 'ADMIN'), role(2, 'OP_COLIS'), role(3, 'OP_STOCK'), role(4, 'Stagiaire')]
const replies = {
    'GET /auth/me': { body: admin },
    'GET /roles': { body: roles },
    // Anna has two roles
    'GET /utilisateurs': {
        body: [admin, { ...operator, roles: ['OP_COLIS', 'Stagiaire'] }],
    },
}
const card = async (name: string) => within(await screen.findByRole('region', { name }))
const sent = (requests: Request[], wanted: string) =>
    requests.filter(({ method }) => method === wanted)

test('counts the roles and their users, and protects the system roles', async () => {
    mockApi(replies)
    renderApp('/roles')

    expect((await card('Rôles définis')).getByText('4')).toBeVisible()
    expect((await card('Utilisateurs assignés')).getByText('2')).toBeVisible()
    expect((await card('Rôles sans utilisateur')).getByText('1')).toBeVisible()
    expect(screen.getByText(/ne donne accès à aucune page/)).toBeVisible()
    for (const name of [
        '1 Administrateur 1 utilisateur Rôle système',
        '2 Opérateur colis 1 utilisateur Rôle système',
        '3 Opérateur stock 0 utilisateur Rôle système',
    ]) {
        expect(screen.getByRole('row', { name })).toBeVisible()
    }
    expect(screen.getAllByRole('button', { name: /^(Modifier|Supprimer)/ })).toHaveLength(2)

    await userEvent.type(screen.getByLabelText('Rechercher un rôle'), 'op_')
    expect(await screen.findByText('2 rôle(s) trouvé(s)')).toBeVisible()
    await userEvent.type(screen.getByLabelText('Rechercher un rôle'), 'x')
    expect(await screen.findByText('Aucun rôle trouvé.')).toBeVisible()
})

test('explains why the roles are missing', async () => {
    mockApi({ ...replies, 'GET /roles': { status: 403, body: { message: 'Refus' } } })
    renderApp('/roles')
    expect(await screen.findByRole('alert')).toHaveTextContent('Refus')
})

test('creates a role in a dialog, with the errors of the API', async () => {
    let refused = true
    const requests = mockApi({
        ...replies,
        'POST /roles': () =>
            refused
                ? { status: 409, body: { message: 'Le rôle Stagiaire existe déjà' } }
                : { status: 201, body: role(5, 'Stagiaire') },
    })
    renderApp('/roles')
    await userEvent.click(await screen.findByRole('button', { name: 'Ajouter un rôle' }))
    const dialog = within(screen.getByRole('dialog', { name: 'Créer un rôle' }))

    await userEvent.click(dialog.getByRole('button', { name: 'Valider' }))
    expect(await dialog.findByText('Le libellé est requis')).toBeVisible()
    expect(sent(requests, 'POST')).toHaveLength(0)

    await userEvent.type(dialog.getByLabelText('Libellé du rôle'), ' Stagiaire {Enter}')
    expect(await dialog.findByRole('alert')).toHaveTextContent('existe déjà')

    refused = false
    await userEvent.click(dialog.getByRole('button', { name: 'Valider' }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(await sent(requests, 'POST')[1].json()).toEqual({ roleLabel: 'Stagiaire' })
})

test('renames a role, or nothing when the dialog is cancelled', async () => {
    const requests = mockApi({ ...replies, 'PATCH /roles/4': { body: role(4, 'Stagiaire 2') } })
    renderApp('/roles')
    const button = await screen.findByRole('button', { name: 'Modifier Stagiaire' })

    await userEvent.click(button)
    await userEvent.click(screen.getByRole('button', { name: 'Annuler' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(sent(requests, 'PATCH')).toHaveLength(0)

    await userEvent.click(button)
    expect(screen.getByLabelText('Libellé du rôle')).toHaveValue('Stagiaire')
    await userEvent.type(screen.getByLabelText('Libellé du rôle'), ' 2{Enter}')
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(await sent(requests, 'PATCH')[0].json()).toEqual({ roleLabel: 'Stagiaire 2' })
})

test('deletes a role after saying what happens to its users, and shows a refusal', async () => {
    const message = 'Des utilisateurs n’ont que ce rôle'
    const requests = mockApi({
        ...replies,
        'DELETE /roles/4': { status: 409, body: { message } },
    })
    renderApp('/roles')
    const button = await screen.findByRole('button', { name: 'Supprimer Stagiaire' })

    await userEvent.click(button)
    expect(screen.getByRole('dialog')).toHaveAccessibleDescription(
        /retiré à 1 utilisateur\. La suppression sera refusée si l’un d’eux n’a que ce rôle/,
    )
    await answerDialog('Revenir')
    expect(sent(requests, 'DELETE')).toHaveLength(0)

    await userEvent.click(button)
    await answerDialog('Continuer')
    expect(await screen.findByRole('alert')).toHaveTextContent(message)
    expect(sent(requests, 'DELETE')).toHaveLength(1)
})
