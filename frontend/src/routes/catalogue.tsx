import { createRoute } from '@tanstack/react-router'
import { z } from 'zod'
import { Icon } from '@/components/Icon'
import { ItemsSection } from '@/components/references'
import { StatCard } from '@/components/StatCard'
import { useAllReferences } from '@/hooks/useReference'
import { useCurrentState } from '@/hooks/useStatistics'
import { checkAccess } from '@/lib/access'
import { formatEuros, formatNumber } from '@/lib/format'
import { itemSchema } from '@/schemas/reference.schema'
import { Route as authenticatedRoute } from './authenticated'
import styles from './catalogue.module.css'

const VIEWS = [
    { view: 'liste', label: 'Liste', icon: 'list' },
    { view: 'carte', label: 'Carte', icon: 'grid' },
] as const

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/catalogue',
    validateSearch: z.object({ vue: z.enum(['liste', 'carte']).optional().catch(undefined) }),
    beforeLoad: ({ context }) => checkAccess(context.user, '/catalogue'),
    component: CataloguePage,
})

function CataloguePage() {
    const { vue = 'liste' } = Route.useSearch()
    const navigate = Route.useNavigate()

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Gestion du catalogue</h1>
                    <p>Gérez les articles proposés dans l’offre fidélité</p>
                </div>
            </div>
            <CatalogueCards />
            <div className={styles.views} role="group" aria-label="Présentation des articles">
                {VIEWS.map(({ view, label, icon }) => (
                    <button
                        key={view}
                        type="button"
                        aria-pressed={view === vue}
                        onClick={() => void navigate({ search: { vue: view }, replace: true })}
                    >
                        <Icon name={icon} size={18} />
                        {label}
                    </button>
                ))}
            </div>
            <ItemsSection view={vue} />
        </>
    )
}

function CatalogueCards() {
    const items = useAllReferences('/articles', itemSchema)
    const state = useCurrentState()
    const status = { error: items.error, onRetry: () => void items.refetch() }
    const count = items.data?.length

    const average = (field: 'valueCents' | 'points') =>
        items.data && count
            ? items.data.reduce((sum, item) => sum + item[field], 0) / count
            : undefined
    const value = average('valueCents')
    const points = average('points')
    const hint = count === 0 ? 'Aucun article' : 'Sur tout le catalogue'

    return (
        <div className="card-grid">
            <StatCard
                icon="catalogue"
                label="Articles du catalogue"
                value={count === undefined ? undefined : formatNumber(count)}
                hint="Au total"
                {...status}
            />
            <StatCard
                icon="value"
                label="Valeur moyenne"
                value={
                    count === 0
                        ? '-'
                        : value === undefined
                          ? undefined
                          : formatEuros(Math.round(value))
                }
                hint={hint}
                {...status}
            />
            <StatCard
                icon="points"
                label="Points moyens"
                value={
                    count === 0
                        ? '-'
                        : points === undefined
                          ? undefined
                          : formatNumber(Math.round(points * 10) / 10)
                }
                hint={hint}
                {...status}
            />
            <StatCard
                icon="siren"
                label="Articles en rupture"
                value={state.data && formatNumber(state.data.outOfStockItems.length)}
                hint="Stock à zéro"
                error={state.error}
                onRetry={() => void state.refetch()}
            />
        </div>
    )
}
