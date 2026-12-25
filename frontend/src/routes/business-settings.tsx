import type { ComponentType } from 'react'
import { createRoute, Link } from '@tanstack/react-router'
import { z } from 'zod'
import {
    ItemsSection,
    PackagingsSection,
    ShippingFeesSection,
    TownsSection,
} from '@/components/references'
import { SettingsSection } from '@/components/SettingsSection'
import { checkAccess } from '@/lib/access'
import { Route as authenticatedRoute } from './authenticated'

const sectionSchema = z.enum(['articles', 'emballages', 'communes', 'frais-envoi', 'parametres'])

const SECTIONS: Record<z.infer<typeof sectionSchema>, { label: string; Section: ComponentType }> = {
    articles: { label: 'Articles', Section: ItemsSection },
    emballages: { label: 'Emballages', Section: PackagingsSection },
    communes: { label: 'Communes', Section: TownsSection },
    'frais-envoi': { label: 'Frais d’envoi', Section: ShippingFeesSection },
    parametres: { label: 'Paramètres', Section: SettingsSection },
}

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/parametres-metier',
    validateSearch: z.object({ section: sectionSchema.optional().catch(undefined) }),
    beforeLoad: ({ context }) => checkAccess(context.user, '/parametres-metier'),
    component: BusinessSettingsPage,
})

function BusinessSettingsPage() {
    const { section = 'articles' } = Route.useSearch()
    const { Section } = SECTIONS[section]

    return (
        <>
            <h1>Paramètres métier</h1>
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
            <Section />
        </>
    )
}
