import { redirect } from '@tanstack/react-router'
import type { IconName } from '@/components/Icon'
import type { User } from '@/schemas/user.schema'

export const ALL_ROLES = ['ADMIN', 'OP_COLIS', 'OP_STOCK']

interface Page {
    to: string
    label: string
    icon: IconName
    roles: readonly string[] | null
}

const HOME = { to: '/', label: 'Tableau de bord', icon: 'dashboard', roles: null } as const

// The menu and the routes share these rules, the API stays the real protection.
export const MENU = [
    {
        label: 'Administration',
        icon: 'administration',
        pages: [
            { to: '/utilisateurs', label: 'Utilisateurs', icon: 'user', roles: ['ADMIN'] },
            { to: '/roles', label: 'Rôles', icon: 'role', roles: ['ADMIN'] },
            { to: '/catalogue', label: 'Catalogue', icon: 'catalogue', roles: ['ADMIN'] },
            {
                to: '/conditionnement',
                label: 'Conditionnement',
                icon: 'packaging',
                roles: ['ADMIN'],
            },
            {
                to: '/parametres-metier',
                label: 'Paramètres métier',
                icon: 'settings',
                roles: ['ADMIN'],
            },
            { to: '/indicateurs', label: 'Indicateurs', icon: 'indicators', roles: ['ADMIN'] },
        ],
    },
    {
        label: 'Gestion des colis',
        icon: 'parcels',
        pages: [
            { to: '/clients', label: 'Clients', icon: 'users', roles: ['ADMIN', 'OP_COLIS'] },
            { to: '/commandes', label: 'Commandes', icon: 'order', roles: ['ADMIN', 'OP_COLIS'] },
            {
                to: '/statistiques',
                label: 'Statistiques',
                icon: 'statistics',
                roles: ['ADMIN', 'OP_COLIS'],
            },
        ],
    },
    {
        label: 'Gestion des stocks',
        icon: 'stocks',
        pages: [
            { to: '/stocks', label: 'Stocks', icon: 'stock', roles: ALL_ROLES },
            {
                to: '/inventaires',
                label: 'Inventaires',
                icon: 'inventory',
                roles: ['ADMIN', 'OP_STOCK'],
            },
            {
                to: '/reapprovisionnement',
                label: 'Réapprovisionnement',
                icon: 'replenishment',
                roles: ['ADMIN', 'OP_STOCK'],
            },
        ],
    },
] as const satisfies readonly { label: string; icon: IconName; pages: readonly Page[] }[]

export const PAGES = [HOME, ...MENU.flatMap(({ pages }) => [...pages])]

export type MenuPage = (typeof PAGES)[number]
type PagePath = MenuPage['to']

export function canOpen(user: User, path: PagePath): boolean {
    const roles: readonly string[] | null = PAGES.find(({ to }) => to === path)?.roles ?? null
    return roles === null || user.roles.some((role) => roles.includes(role))
}

export function checkAccess(user: User, path: PagePath): void {
    if (!canOpen(user, path)) throw redirect({ to: '/acces-refuse' })
}
