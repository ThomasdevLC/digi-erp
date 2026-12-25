import { useState } from 'react'
import { createRoute } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { UserForm } from '@/components/UserForm'
import { useUpdateUser, useUsers } from '@/hooks/useUsers'
import { checkAccess } from '@/lib/access'
import type { User } from '@/schemas/user.schema'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/utilisateurs',
    beforeLoad: ({ context }) => checkAccess(context.user, '/utilisateurs'),
    component: UsersPage,
})

function UsersPage() {
    const users = useUsers()
    const updateUser = useUpdateUser()
    const [edited, setEdited] = useState<User | 'new' | null>(null)

    return (
        <>
            <h1>Utilisateurs</h1>
            <button type="button" onClick={() => setEdited('new')}>
                Créer un utilisateur
            </button>
            {edited && (
                <UserForm
                    key={edited === 'new' ? 'new' : edited.id}
                    user={edited === 'new' ? undefined : edited}
                    onClose={() => setEdited(null)}
                />
            )}
            {updateUser.error && <ErrorAlert error={updateUser.error} />}
            {users.isPending && <p role="status">Chargement…</p>}
            {users.isError && (
                <ErrorAlert error={users.error} onRetry={() => void users.refetch()} />
            )}
            {users.data && (
                <table>
                    <caption>Comptes utilisateurs</caption>
                    <thead>
                        <tr>
                            <th scope="col">Nom</th>
                            <th scope="col">Email</th>
                            <th scope="col">Rôles</th>
                            <th scope="col">Statut</th>
                            <th scope="col">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {users.data.map((user) => (
                            <tr key={user.id}>
                                <td>
                                    {user.firstname} {user.lastname}
                                </td>
                                <td>{user.email}</td>
                                <td>{user.roles.join(', ')}</td>
                                <td>{user.active ? 'Actif' : 'Désactivé'}</td>
                                <td>
                                    <button
                                        type="button"
                                        aria-label={`Modifier ${user.email}`}
                                        onClick={() => setEdited(user)}
                                    >
                                        Modifier
                                    </button>
                                    <button
                                        type="button"
                                        aria-label={`${user.active ? 'Désactiver' : 'Réactiver'} ${user.email}`}
                                        disabled={updateUser.isPending}
                                        onClick={() =>
                                            updateUser.mutate({
                                                id: user.id,
                                                changes: { active: !user.active },
                                            })
                                        }
                                    >
                                        {user.active ? 'Désactiver' : 'Réactiver'}
                                    </button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            )}
        </>
    )
}
