import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { createRoute } from '@tanstack/react-router'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Field } from '@/components/Field'
import { useActivity, useCurrentState } from '@/hooks/useStatistics'
import { checkAccess } from '@/lib/access'
import { formatDuration, formatEuros, formatNumber, toParisDay } from '@/lib/format'
import { ApiError } from '@/lib/http-client'
import { periodSearchSchema } from '@/schemas/statistics.schema'
import type { Period } from '@/schemas/statistics.schema'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/indicateurs',
    validateSearch: periodSearchSchema,
    beforeLoad: ({ context }) => checkAccess(context.user, '/indicateurs'),
    component: StatisticsPage,
})

function StatisticsPage() {
    // Current month by default
    const today = toParisDay(new Date())
    const { start = `${today.slice(0, 8)}01`, end = today } = Route.useSearch()

    return (
        <>
            <h1>Indicateurs</h1>
            <CurrentState />
            <h2>Activité sur une période</h2>
            <Activity key={`${start} ${end}`} period={{ start, end }} />
        </>
    )
}

function CurrentState() {
    const { data: state, isPending, error, refetch } = useCurrentState()

    return (
        <section aria-label="État actuel">
            <h2>État actuel</h2>
            {isPending && <p role="status">Chargement…</p>}
            {error && <ErrorAlert error={error} onRetry={() => void refetch()} />}
            {state && (
                <dl>
                    <dt>Commandes en attente</dt>
                    <dd>{formatNumber(state.pendingOrders)}</dd>
                    <dt>Commandes en préparation</dt>
                    <dd>{formatNumber(state.ongoingOrders)}</dd>
                    <dt>Articles en rupture</dt>
                    <dd>
                        {formatNumber(state.outOfStockItems.length)}
                        {state.outOfStockItems.length > 0 &&
                            ` : ${state.outOfStockItems.join(', ')}`}
                    </dd>
                </dl>
            )}
        </section>
    )
}

function Activity({ period }: { period: Period }) {
    const navigate = Route.useNavigate()
    const [typed, setTyped] = useState(period)
    const { data: activity, isPending, isError, error, refetch } = useActivity(period)
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const hasFieldErrors = Object.keys(fieldErrors).length > 0

    const show = (event: SubmitEvent) => {
        event.preventDefault()
        if (typed.start === period.start && typed.end === period.end) void refetch()
        else void navigate({ search: typed })
    }

    return (
        <section aria-label="Activité">
            <form onSubmit={show} noValidate>
                <Field
                    label="Du"
                    type="date"
                    value={typed.start}
                    error={fieldErrors.start}
                    onChange={(event) => setTyped({ ...typed, start: event.target.value })}
                />
                <Field
                    label="Au (inclus)"
                    type="date"
                    value={typed.end}
                    error={fieldErrors.end}
                    onChange={(event) => setTyped({ ...typed, end: event.target.value })}
                />
                <button type="submit">Afficher</button>
            </form>
            {isPending && <p role="status">Chargement…</p>}
            {isError && (
                <ErrorAlert
                    error={error}
                    onRetry={hasFieldErrors ? undefined : () => void refetch()}
                />
            )}
            {activity && !isError && (
                <>
                    <dl>
                        <dt>Commandes créées</dt>
                        <dd>{formatNumber(activity.createdOrders)}</dd>
                        <dt>Commandes expédiées</dt>
                        <dd>{formatNumber(activity.shippedOrders)}</dd>
                        <dt>Délai moyen entre création et expédition</dt>
                        <dd>
                            {activity.averageDelaySeconds === null
                                ? 'Aucune expédition'
                                : formatDuration(activity.averageDelaySeconds)}
                        </dd>
                        <dt>Points des articles expédiés</dt>
                        <dd>{formatNumber(activity.shippedPoints)}</dd>
                        <dt>Valeur des articles expédiés</dt>
                        <dd>{formatEuros(activity.shippedValueCents)}</dd>
                        <dt>Frais d’envoi des commandes expédiées</dt>
                        <dd>{formatEuros(activity.shippingCents)}</dd>
                    </dl>
                    {activity.topItems.length > 0 && (
                        <table>
                            <caption>Articles les plus expédiés</caption>
                            <thead>
                                <tr>
                                    <th scope="col">Article</th>
                                    <th scope="col">Quantité</th>
                                </tr>
                            </thead>
                            <tbody>
                                {activity.topItems.map(({ itemId, itemName, quantity }) => (
                                    <tr key={itemId}>
                                        <td>{itemName}</td>
                                        <td>{formatNumber(quantity)}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </>
            )}
        </section>
    )
}
