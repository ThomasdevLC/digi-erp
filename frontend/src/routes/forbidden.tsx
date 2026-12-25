import { createRoute } from '@tanstack/react-router'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/acces-refuse',
    component: () => (
        <>
            <h1>Accès refusé</h1>
            <p>Votre rôle ne donne pas accès à cette page.</p>
        </>
    ),
})
