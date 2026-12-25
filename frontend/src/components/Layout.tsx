import { useQuery } from '@tanstack/react-query'
import { Link, Outlet } from '@tanstack/react-router'
import { profileQueryOptions, useLogout } from '@/hooks/useAuth'
import { canOpen, PAGES } from '@/lib/access'

export function Layout() {
    const { data: user } = useQuery(profileQueryOptions)
    const logout = useLogout()

    return (
        <>
            <header>
                <nav aria-label="Menu principal">
                    {user &&
                        PAGES.filter(({ to }) => canOpen(user, to)).map(({ to, label }) => (
                            <Link key={to} to={to} activeOptions={{ includeSearch: false }}>
                                {label}
                            </Link>
                        ))}
                </nav>
                <span>{user?.email}</span>
                <button type="button" onClick={() => logout.mutate()} disabled={logout.isPending}>
                    Se déconnecter
                </button>
            </header>
            <main>
                <Outlet />
            </main>
        </>
    )
}
