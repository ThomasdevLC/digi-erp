import { useState } from 'react'
import { createRoute } from '@tanstack/react-router'
import { Avatar } from '@/components/Avatar'
import { CreateButton } from '@/components/CreateButton'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Icon } from '@/components/Icon'
import { PageHeader } from '@/components/PageHeader'
import { Pagination } from '@/components/Pagination'
import { QueryStatus } from '@/components/QueryStatus'
import { RoleBadges } from '@/components/RoleBadges'
import { SearchField } from '@/components/SearchField'
import { StatCard } from '@/components/StatCard'
import { Table } from '@/components/Table'
import { UserForm } from '@/components/UserForm'
import { useConfirm } from '@/hooks/useConfirm'
import { useUpdateUser, useUsers } from '@/hooks/useUsers'
import { useLocalList } from '@/hooks/useLocalList'
import { checkAccess } from '@/lib/access'
import { formatNumber } from '@/lib/format'
import { fullName } from '@/schemas/user.schema'
import type { User } from '@/schemas/user.schema'
import { Route as authenticatedRoute } from './authenticated'
import styles from './users.module.css'

const COLUMNS = ['Utilisateur', 'Email', 'Rôles', 'Statut', 'Actions']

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
            <PageHeader
                title="Gestion des utilisateurs"
                subtitle="Gérez les comptes et les rôles de votre équipe"
            />
            {users.data && <UserCards users={users.data} />}
            {edited && (
                <UserForm
                    user={edited === 'new' ? undefined : edited}
                    onClose={() => setEdited(null)}
                />
            )}
            <QueryStatus query={users} />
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

    const list = useLocalList(users, (user) => `${fullName(user)} ${user.email}`)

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
                <SearchField label="Rechercher un utilisateur" {...list.search} />
                <CreateButton label="Créer un utilisateur" onClick={() => onEdit('new')} />
            </div>
            {updateUser.error && <ErrorAlert error={updateUser.error} />}
            {list.total === 0 ? (
                <p role="status">Aucun utilisateur trouvé.</p>
            ) : (
                <Table
                    caption={`${formatNumber(list.total)} utilisateur(s) trouvé(s)`}
                    columns={COLUMNS}
                >
                    <tbody>
                        {list.rows.map((user) => (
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
            <Pagination {...list.pagination} />
        </section>
    )
}
