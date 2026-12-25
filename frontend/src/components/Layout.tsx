import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link, Outlet } from '@tanstack/react-router'
import { profileQueryOptions, useLogout } from '@/hooks/useAuth'
import { canOpen, MENU, PAGES } from '@/lib/access'
import type { MenuPage } from '@/lib/access'
import { fullName, roleName } from '@/schemas/user.schema'
import { Icon } from './Icon'
import styles from './Layout.module.css'

// Below, the open menu would hide the page: it starts reduced and closes after a choice
const MIN_WIDTH_FOR_OPEN_MENU = 1024
const hasRoomForMenu = () => window.innerWidth >= MIN_WIDTH_FOR_OPEN_MENU

export function Layout() {
    const { data: user } = useQuery(profileQueryOptions)
    const logout = useLogout()
    const [isOpen, setOpen] = useState(hasRoomForMenu)

    const pageLink = ({ to, label, icon }: MenuPage) => (
        <Link
            key={to}
            to={to}
            title={isOpen ? undefined : label}
            activeOptions={{ includeSearch: false }}
            onClick={() => setOpen((open) => open && hasRoomForMenu())}
        >
            <Icon name={icon} />
            <span className={styles.label}>{label}</span>
        </Link>
    )

    return (
        <div className={styles.layout} data-menu={isOpen ? 'open' : 'reduced'}>
            <header className={styles.sidebar}>
                <div className={styles.brand}>
                    <img src="/logo.png" alt="" width="36" height="36" />
                    <span className={styles.name}>Digicheese</span>
                    <button
                        type="button"
                        className={styles.toggle}
                        aria-expanded={isOpen}
                        aria-controls="main-menu"
                        aria-label={isOpen ? 'Réduire le menu' : 'Ouvrir le menu'}
                        onClick={() => setOpen(!isOpen)}
                    >
                        <Icon name="collapse" size={32} />
                        <Icon name={isOpen ? 'close' : 'menu'} size={28} />
                    </button>
                </div>
                <div className={styles.content} id="main-menu">
                    <nav aria-label="Menu principal">
                        {user && (
                            <>
                                {pageLink(PAGES[0])}
                                {MENU.map(({ label, icon, pages }) => {
                                    const allowed = pages.filter(({ to }) => canOpen(user, to))
                                    if (allowed.length === 0) return null
                                    return (
                                        <details key={label} open>
                                            <summary title={isOpen ? undefined : label}>
                                                <Icon name={icon} size={24} />
                                                <span className={styles.label}>{label}</span>
                                                <Icon name="chevron" />
                                            </summary>
                                            {allowed.map(pageLink)}
                                        </details>
                                    )
                                })}
                            </>
                        )}
                    </nav>
                    <div className={styles.account}>
                        {user && (
                            <div className={styles.user} title={user.email}>
                                <span className={styles.avatar}>
                                    <Icon name="user" />
                                </span>
                                <span className={styles.label}>
                                    {fullName(user)}
                                    <small>{user.roles.map(roleName).join(', ')}</small>
                                </span>
                            </div>
                        )}
                        <button
                            type="button"
                            title={isOpen ? undefined : 'Se déconnecter'}
                            onClick={() => logout.mutate()}
                            disabled={logout.isPending}
                        >
                            <Icon name="logout" />
                            <span className={styles.label}>Se déconnecter</span>
                        </button>
                    </div>
                </div>
            </header>
            <main className={styles.main}>
                <Outlet />
            </main>
        </div>
    )
}
