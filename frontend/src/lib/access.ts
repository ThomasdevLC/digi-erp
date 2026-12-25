import { redirect } from '@tanstack/react-router'
import type { User } from '@/schemas/user.schema'

export const ALL_ROLES = ['ADMIN', 'OP_COLIS', 'OP_STOCK']

// The menu and the routes share these rules, the API stays the real protection.
export const PAGES = [
    { to: '/', label: 'Accueil', roles: null },
    { to: '/utilisateurs', label: 'Utilisateurs', roles: ['ADMIN'] },
    { to: '/clients', label: 'Clients', roles: ['ADMIN', 'OP_COLIS'] },
    { to: '/commandes', label: 'Commandes', roles: ['ADMIN', 'OP_COLIS'] },
    { to: '/stocks', label: 'Stocks', roles: ALL_ROLES },
    { to: '/inventaires', label: 'Inventaires', roles: ['ADMIN', 'OP_STOCK'] },
    { to: '/reapprovisionnement', label: 'Réapprovisionnement', roles: ['ADMIN', 'OP_STOCK'] },
    { to: '/statistiques', label: 'Statistiques', roles: ['ADMIN', 'OP_COLIS'] },
    { to: '/indicateurs', label: 'Indicateurs', roles: ['ADMIN'] },
    { to: '/parametres-metier', label: 'Paramètres métier', roles: ['ADMIN'] },
] as const satisfies readonly { to: string; label: string; roles: readonly string[] | null }[]

type PagePath = (typeof PAGES)[number]['to']

export function canOpen(user: User, path: PagePath): boolean {
    const roles: readonly string[] | null = PAGES.find(({ to }) => to === path)?.roles ?? null
    return roles === null || user.roles.some((role) => roles.includes(role))
}

export function checkAccess(user: User, path: PagePath): void {
    if (!canOpen(user, path)) throw redirect({ to: '/acces-refuse' })
}
