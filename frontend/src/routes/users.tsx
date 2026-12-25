import { useState } from 'react'
import { createRoute } from '@tanstack/react-router'
import { Avatar } from '@/components/Avatar'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Icon } from '@/components/Icon'
import { Pagination } from '@/components/Pagination'
import { RoleBadges } from '@/components/RoleBadges'
import { SearchField } from '@/components/SearchField'
import { StatCard } from '@/components/StatCard'
import { Table } from '@/components/Table'
import { UserForm } from '@/components/UserForm'
import { useConfirm } from '@/hooks/useConfirm'
import { useUpdateUser, useUsers } from '@/hooks/useUsers'
import { checkAccess } from '@/lib/access'
import { formatNumber } from '@/lib/format'
import { fullName } from '@/schemas/user.schema'
import type { User } from '@/schemas/user.schema'
import { Route as authenticatedRoute } from './authenticated'
import styles from './users.module.css'

const PAGE_SIZE = 10

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/utilisateurs',
    beforeLoad: ({ context }) => checkAccess(context.user, '/utilisateurs'),
    component: UsersPage,
})

function UsersPage() {
    const users = useUsers()
    const [edited, setEdited] = useState<User | 'new' | null>(null)

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Gestion des utilisateurs</h1>
                    <p>Gérez les comptes et les rôles de votre équipe</p>
                </div>
            </div>
            {users.data && <UserCards users={users.data} />}
            {edited && (
                <div className={`panel ${styles.form}`}>
                    <UserForm
                        key={edited === 'new' ? 'new' : edited.id}
                        user={edited === 'new' ? undefined : edited}
                        onClose={() => setEdited(null)}
                    />
                </div>
            )}
            {users.isPending && <p role="status">Chargement…</p>}
            {users.isError && (
                <ErrorAlert error={users.error} onRetry={() => void users.refetch()} />
            )}
            {users.data && <UserList users={users.data} onEdit={setEdited} />}
        </>
    )
}

// An account with several roles counts in each of them
function UserCards({ users }: { users: User[] }) {
    const total = (role: string) =>
        formatNumber(users.filter(({ roles }) => roles.includes(role)).length)
    const active = users.filter((user) => user.active).length

    return (
        <div className="card-grid">
            <StatCard
                icon="users"
                label="Total utilisateurs"
                value={formatNumber(users.length)}
                hint={`dont ${formatNumber(active)} actif(s)`}
            />
            <StatCard icon="admin" label="Administrateurs" value={total('ADMIN')} hint="Au total" />
            <StatCard
                icon="user"
                label="Opérateurs colis"
                value={total('OP_COLIS')}
                hint="Au total"
            />
            <StatCard
                icon="user"
                label="Opérateurs stock"
                value={total('OP_STOCK')}
                hint="Au total"
            />
        </div>
    )
}

interface UserListProps {
    users: User[]
    onEdit: (user: User | 'new') => void
}

function UserList({ users, onEdit }: UserListProps) {
    const { confirm, dialog } = useConfirm()
    const updateUser = useUpdateUser()
    const [search, setSearch] = useState({ text: '', page: 1 })

    const found = users.filter((user) =>
        `${fullName(user)} ${user.email}`.toLowerCase().includes(search.text.toLowerCase()),
    )
    const totalPages = Math.ceil(found.length / PAGE_SIZE)
    // The list may have become shorter
    const page = Math.min(search.page, Math.max(totalPages, 1))

    const toggle = async (user: User) => {
        const confirmed =
            !user.active ||
            (await confirm({
                title: 'Êtes-vous sûr de vouloir désactiver cet utilisateur ?',
                message: `${fullName(user)} (${user.email}) sera déconnecté et ne pourra plus se connecter. Vous pourrez réactiver son compte.`,
                danger: true,
            }))
        if (confirmed) updateUser.mutate({ id: user.id, changes: { active: !user.active } })
    }

    return (
        <section className="panel" aria-label="Utilisateurs">
            {dialog}
            <div className="toolbar">
                <SearchField
                    label="Rechercher un utilisateur"
                    placeholder="Rechercher un utilisateur"
                    value={search.text}
                    onSearch={(text) => setSearch({ text, page: 1 })}
                />
                <button
                    type="button"
                    className="button-accent button-small"
                    onClick={() => onEdit('new')}
                >
                    <Icon name="plus" size={16} />
                    Créer un utilisateur
                </button>
            </div>
            {updateUser.error && <ErrorAlert error={updateUser.error} />}
            {found.length === 0 ? (
                <p role="status">Aucun utilisateur trouvé.</p>
            ) : (
                <Table>
                    <caption>{formatNumber(found.length)} utilisateur(s) trouvé(s)</caption>
                    <thead>
                        <tr>
                            <th scope="col">Utilisateur</th>
                            <th scope="col">Email</th>
                            <th scope="col">Rôles</th>
                            <th scope="col">Statut</th>
                            <th scope="col">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {found.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE).map((user) => (
                            <tr key={user.id}>
                                <td className={styles.name}>
                                    <Avatar name={fullName(user)} />
                                    {fullName(user)}
                                </td>
                                <td className={styles.email}>{user.email}</td>
                                <td>
                                    <RoleBadges roles={user.roles} />
                                </td>
                                <td>{user.active ? 'Actif' : 'Désactivé'}</td>
                                <td className={styles.actions}>
                                    <button
                                        type="button"
                                        aria-label={`Modifier ${user.email}`}
                                        title="Modifier"
                                        onClick={() => onEdit(user)}
                                    >
                                        <Icon name="edit" size={18} />
                                    </button>
                                    <button
                                        type="button"
                                        className={user.active ? 'button-danger' : undefined}
                                        aria-label={`${user.active ? 'Désactiver' : 'Réactiver'} ${user.email}`}
                                        disabled={updateUser.isPending}
                                        onClick={() => void toggle(user)}
                                    >
                                        {user.active ? 'Désactiver' : 'Réactiver'}
                                    </button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </Table>
            )}
            <Pagination
                page={page}
                totalPages={totalPages}
                onChange={(newPage) => setSearch({ ...search, page: newPage })}
            />
        </section>
    )
}
