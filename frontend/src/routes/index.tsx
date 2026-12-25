import { createRoute } from '@tanstack/react-router'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/',
    component: () => <h1>Accueil Digicheese</h1>,
})
