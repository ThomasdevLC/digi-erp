import { useState } from 'react'
import { createRoute } from '@tanstack/react-router'
import { saveRole } from '@/api/users.api'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Icon } from '@/components/Icon'
import { Pagination } from '@/components/Pagination'
import { ReferenceForm } from '@/components/ReferenceForm'
import { RowActions } from '@/components/RowActions'
import { SearchField } from '@/components/SearchField'
import { StatCard } from '@/components/StatCard'
import { Table } from '@/components/Table'
import { useConfirm } from '@/hooks/useConfirm'
import { useDeleteReference } from '@/hooks/useReference'
import { useRoles, useUsers } from '@/hooks/useUsers'
import { checkAccess } from '@/lib/access'
import { formatNumber } from '@/lib/format'
import { isSystemRole, roleInputSchema, roleName } from '@/schemas/user.schema'
import type { Role, User } from '@/schemas/user.schema'
import { Route as authenticatedRoute } from './authenticated'
import badges from '@/components/RoleBadges.module.css'
import styles from './roles.module.css'

const PAGE_SIZE = 10

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/roles',
    beforeLoad: ({ context }) => checkAccess(context.user, '/roles'),
    component: RolesPage,
})

const countUsers = (users: User[], { roleLabel }: Role) =>
    users.filter(({ roles }) => roles.includes(roleLabel)).length

const usersText = (count: number) => `${formatNumber(count)} utilisateur${count > 1 ? 's' : ''}`

function RolesPage() {
    const roles = useRoles()
    const users = useUsers()
    const error = roles.error ?? users.error

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Gestion des rôles</h1>
                    <p>Définissez les rôles attribuables aux utilisateurs de l’application</p>
                </div>
            </div>
            {error ? (
                <ErrorAlert
                    error={error}
                    onRetry={() => {
                        void roles.refetch()
                        void users.refetch()
                    }}
                />
            ) : roles.data && users.data ? (
                <>
                    <RoleCards roles={roles.data} users={users.data} />
                    <RoleList roles={roles.data} users={users.data} />
                </>
            ) : (
                <p role="status">Chargement…</p>
            )}
        </>
    )
}

interface RolesProps {
    roles: Role[]
    users: User[]
}

function RoleCards({ roles, users }: RolesProps) {
    const assigned = users.filter((user) => user.roles.length > 0).length
    const unused = roles.filter((role) => countUsers(users, role) === 0).length

    return (
        <div className="card-grid">
            <StatCard
                icon="roles"
                label="Rôles définis"
                value={formatNumber(roles.length)}
                hint="Dans le système"
            />
            <StatCard
                icon="role"
                label="Utilisateurs assignés"
                value={formatNumber(assigned)}
                hint="Avec au moins un rôle"
            />
            <StatCard
                icon="unassigned"
                label="Rôles sans utilisateur"
                value={formatNumber(unused)}
                hint="Non attribués"
            />
        </div>
    )
}

function RoleList({ roles, users }: RolesProps) {
    const [search, setSearch] = useState({ text: '', page: 1 })
    const [edited, setEdited] = useState<Role | 'new' | null>(null)
    const deletion = useDeleteReference('/roles')
    const { confirm, dialog } = useConfirm()
    const role = edited === 'new' || edited === null ? undefined : edited

    const found = roles.filter(({ roleLabel }) =>
        `${roleName(roleLabel)} ${roleLabel}`.toLowerCase().includes(search.text.toLowerCase()),
    )
    const totalPages = Math.ceil(found.length / PAGE_SIZE)
    // The list may have become shorter
    const page = Math.min(search.page, Math.max(totalPages, 1))

    const remove = async (deleted: Role) => {
        const count = countUsers(users, deleted)
        const consequence =
            count === 0
                ? 'Aucun utilisateur ne l’a.'
                : `Il sera retiré à ${usersText(count)}. La suppression sera refusée si l’un d’eux n’a que ce rôle.`
        const confirmed = await confirm({
            title: 'Êtes-vous sûr de vouloir supprimer ce rôle ?',
            message: `« ${deleted.roleLabel} » sera supprimé définitivement. ${consequence}`,
            danger: true,
        })
        if (confirmed) deletion.mutate(deleted.id)
    }

    return (
        <section className="panel" aria-label="Rôles">
            {dialog}
            {edited && (
                <ReferenceForm
                    title={role ? 'Modifier un rôle' : 'Créer un rôle'}
                    inputSchema={roleInputSchema}
                    fields={[{ name: 'roleLabel', label: 'Libellé du rôle' }]}
                    values={{ roleLabel: role?.roleLabel ?? '' }}
                    save={(input) => saveRole(role?.id, input)}
                    onClose={() => setEdited(null)}
                />
            )}
            <div className="toolbar">
                <SearchField
                    label="Rechercher un rôle"
                    placeholder="Rechercher un rôle"
                    value={search.text}
                    onSearch={(text) => setSearch({ text, page: 1 })}
                />
                <button
                    type="button"
                    className="button-accent button-small"
                    onClick={() => setEdited('new')}
                >
                    <Icon name="plus" size={16} />
                    Ajouter un rôle
                </button>
            </div>
            <p className="note">
                Un rôle ajouté ici ne donne accès à aucune page : seuls les rôles système ouvrent
                des droits.
            </p>
            {deletion.error && <ErrorAlert error={deletion.error} />}
            {found.length === 0 ? (
                <p role="status">Aucun rôle trouvé.</p>
            ) : (
                <Table>
                    <caption>{formatNumber(found.length)} rôle(s) trouvé(s)</caption>
                    <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Libellé du rôle</th>
                            <th scope="col">Utilisateurs</th>
                            <th scope="col">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {found.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE).map((current) => (
                            <tr key={current.id}>
                                <td>{current.id}</td>
                                <td className={styles.label}>{roleName(current.roleLabel)}</td>
                                <td>
                                    <span className={badges.badge} data-role={current.roleLabel}>
                                        {usersText(countUsers(users, current))}
                                    </span>
                                </td>
                                <td>
                                    {isSystemRole(current.roleLabel) ? (
                                        <span className="note">Rôle système</span>
                                    ) : (
                                        <RowActions
                                            name={current.roleLabel}
                                            isDeleting={deletion.isPending}
                                            onEdit={() => setEdited(current)}
                                            onDelete={() => void remove(current)}
                                        />
                                    )}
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
