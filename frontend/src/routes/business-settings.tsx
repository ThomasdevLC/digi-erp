import type { ComponentType } from 'react'
import { createRoute, Link, redirect } from '@tanstack/react-router'
import { z } from 'zod'
import { ShippingFeesSection, TownsSection } from '@/components/references'
import { SettingsSection } from '@/components/SettingsSection'
import { checkAccess } from '@/lib/access'
import { Route as authenticatedRoute } from './authenticated'

const sectionSchema = z.enum(['communes', 'frais-envoi', 'parametres'])

// These sections became pages, their previous addresses still work
const MOVED = { articles: '/catalogue', emballages: '/conditionnement' } as const
const movedSchema = z.enum(['articles', 'emballages'])

const SECTIONS: Record<z.infer<typeof sectionSchema>, { label: string; Section: ComponentType }> = {
    communes: { label: 'Communes', Section: TownsSection },
    'frais-envoi': { label: 'Frais d’envoi', Section: ShippingFeesSection },
    parametres: { label: 'Paramètres', Section: SettingsSection },
}

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/parametres-metier',
    validateSearch: z.object({
        section: z.union([sectionSchema, movedSchema]).optional().catch(undefined),
    }),
    beforeLoad: ({ context, search }) => {
        checkAccess(context.user, '/parametres-metier')
        const moved = movedSchema.safeParse(search.section)
        if (moved.success) throw redirect({ to: MOVED[moved.data], replace: true })
    },
    component: BusinessSettingsPage,
})

function BusinessSettingsPage() {
    const section = sectionSchema.catch('communes').parse(Route.useSearch().section)
    const { Section } = SECTIONS[section]

    return (
        <>
            <div className="page-header">
                <div>
                    <h1>Paramètres métier</h1>
                    <p>Gérez les communes, les frais d’envoi et les règles de calcul</p>
                </div>
            </div>
            <nav aria-label="Référentiels" className="tabs">
                {sectionSchema.options.map((option) => (
                    <Link
                        key={option}
                        to="/parametres-metier"
                        search={{ section: option }}
                        aria-current={option === section ? 'page' : undefined}
                    >
                        {SECTIONS[option].label}
                    </Link>
                ))}
            </nav>
            <Section key={section} />
        </>
    )
}
