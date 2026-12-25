import type { ReactNode } from 'react'

// Drawings of Lucide (https://lucide.dev), ISC License, Copyright (c) Lucide Icons and Contributors
const ICONS = {
    dashboard: (
        <>
            <path d="M12 16v5" /> <path d="M16 14.639V21" /> <path d="M20 10.656V21" />{' '}
            <path d="m22 3-8.646 8.646a.5.5 0 0 1-.708 0L9.354 8.354a.5.5 0 0 0-.707 0L2 15" />{' '}
            <path d="M4 18.463V21" /> <path d="M8 14.656V21" />
        </>
    ),
    administration: (
        <>
            <path d="M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z" />{' '}
            <path d="M14 2v5a1 1 0 0 0 1 1h5" /> <path d="M8 12h8" /> <path d="M10 11v2" />{' '}
            <path d="M8 17h8" /> <path d="M14 16v2" />
        </>
    ),
    user: (
        <>
            <circle cx="12" cy="8" r="5" /> <path d="M20 21a8 8 0 0 0-16 0" />
        </>
    ),
    users: (
        <>
            <path d="M18 21a8 8 0 0 0-16 0" /> <circle cx="10" cy="8" r="5" />{' '}
            <path d="M22 20c0-3.37-2-6.5-4-8a5 5 0 0 0-.45-8.3" />
        </>
    ),
    settings: (
        <>
            <path d="M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915" />{' '}
            <circle cx="12" cy="12" r="3" />
        </>
    ),
    indicators: (
        <>
            <path d="m12 14 4-4" /> <path d="M3.34 19a10 10 0 1 1 17.32 0" />
        </>
    ),
    parcels: (
        <>
            <path d="M12 22v-9" />{' '}
            <path d="M15.17 2.21a1.67 1.67 0 0 1 1.63 0L21 4.57a1.93 1.93 0 0 1 0 3.36L8.82 14.79a1.66 1.66 0 0 1-1.64 0L3 12.43a1.93 1.93 0 0 1 0-3.36z" />{' '}
            <path d="M20 13v3.87a2.06 2.06 0 0 1-1.11 1.83l-6 3.08a1.93 1.93 0 0 1-1.78 0l-6-3.08A2.06 2.06 0 0 1 4 16.87V13" />{' '}
            <path d="M21 12.43a1.93 1.93 0 0 0 0-3.36L8.83 2.2a1.64 1.64 0 0 0-1.63 0L3 4.57a1.93 1.93 0 0 0 0 3.36l12.18 6.86a1.64 1.64 0 0 0 1.63 0z" />
        </>
    ),
    order: (
        <>
            <path d="M11 21.73a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73z" />{' '}
            <path d="M12 22V12" /> <polyline points="3.29 7 12 12 20.71 7" />{' '}
            <path d="m7.5 4.27 9 5.15" />
        </>
    ),
    statistics: (
        <>
            <path d="M3 3v16a2 2 0 0 0 2 2h16" /> <path d="M18 17V9" /> <path d="M13 17V5" />{' '}
            <path d="M8 17v-3" />
        </>
    ),
    stocks: (
        <>
            <path d="M2.97 12.92A2 2 0 0 0 2 14.63v3.24a2 2 0 0 0 .97 1.71l3 1.8a2 2 0 0 0 2.06 0L12 19v-5.5l-5-3z" />{' '}
            <path d="m7 16.5-4.74-2.85" /> <path d="m7 16.5 5-3" /> <path d="M7 16.5v5.17" />{' '}
            <path d="M12 13.5V19l3.97 2.38a2 2 0 0 0 2.06 0l3-1.8a2 2 0 0 0 .97-1.71v-3.24a2 2 0 0 0-.97-1.71L17 10.5z" />{' '}
            <path d="m17 16.5-5-3" /> <path d="m17 16.5 4.74-2.85" /> <path d="M17 16.5v5.17" />{' '}
            <path d="M7.97 4.42A2 2 0 0 0 7 6.13v4.37l5 3 5-3V6.13a2 2 0 0 0-.97-1.71l-3-1.8a2 2 0 0 0-2.06 0z" />{' '}
            <path d="M12 8 7.26 5.15" /> <path d="m12 8 4.74-2.85" /> <path d="M12 13.5V8" />
        </>
    ),
    stock: (
        <>
            <path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z" />{' '}
            <path d="m3.3 7 8.7 5 8.7-5" /> <path d="M12 22V12" />
        </>
    ),
    inventory: (
        <>
            <rect width="8" height="4" x="8" y="2" rx="1" ry="1" />{' '}
            <path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2" />{' '}
            <path d="M12 11h4" /> <path d="M12 16h4" /> <path d="M8 11h.01" />{' '}
            <path d="M8 16h.01" />
        </>
    ),
    replenishment: (
        <>
            <path d="M12 22V12" /> <path d="M16 17h6" /> <path d="M19 14v6" />{' '}
            <path d="M21 10.535V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.729l7 4a2 2 0 0 0 2 .001l1.675-.955" />{' '}
            <path d="M3.29 7 12 12l8.71-5" /> <path d="m7.5 4.27 8.997 5.148" />
        </>
    ),
    logout: (
        <>
            <path d="m16 17 5-5-5-5" /> <path d="M21 12H9" />{' '}
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
        </>
    ),
    collapse: (
        <>
            <circle cx="12" cy="12" r="10" /> <path d="m14 16-4-4 4-4" />
        </>
    ),
    menu: (
        <>
            <path d="M4 5h16" /> <path d="M4 12h16" /> <path d="M4 19h16" />
        </>
    ),
    chevron: (
        <>
            <path d="m6 9 6 6 6-6" />
        </>
    ),
    sortable: (
        <>
            <path d="m7 15 5 5 5-5" /> <path d="m7 9 5-5 5 5" />
        </>
    ),
    ascending: (
        <>
            <path d="m18 15-6-6-6 6" />
        </>
    ),
    descending: (
        <>
            <path d="m6 9 6 6 6-6" />
        </>
    ),
    admin: (
        <>
            <path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z" />{' '}
            <path d="m9 12 2 2 4-4" />
        </>
    ),
    bell: (
        <>
            <path d="M10.268 21a2 2 0 0 0 3.464 0" />{' '}
            <path d="M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326" />
        </>
    ),
    truck: (
        <>
            <path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2" />{' '}
            <path d="M15 18H9" />{' '}
            <path d="M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14" />{' '}
            <circle cx="17" cy="18" r="2" /> <circle cx="7" cy="18" r="2" />
        </>
    ),
    siren: (
        <>
            <path d="M7 18v-6a5 5 0 1 1 10 0v6" />{' '}
            <path d="M5 21a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-1a2 2 0 0 0-2-2H7a2 2 0 0 0-2 2z" />{' '}
            <path d="M21 12h1" /> <path d="M18.5 4.5 18 5" /> <path d="M2 12h1" />{' '}
            <path d="M12 2v1" /> <path d="m4.929 4.929.707.707" /> <path d="M12 12v6" />
        </>
    ),
    up: (
        <>
            <path d="M16 7h6v6" /> <path d="m22 7-8.5 8.5-5-5L2 17" />
        </>
    ),
    down: (
        <>
            <path d="M16 17h6v-6" /> <path d="m22 17-8.5-8.5-5 5L2 7" />
        </>
    ),
    stable: (
        <>
            <path d="M5 12h14" />
        </>
    ),
    edit: (
        <>
            <path d="M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z" />{' '}
            <path d="m15 5 4 4" />
        </>
    ),
    close: (
        <>
            <path d="M18 6 6 18" /> <path d="m6 6 12 12" />
        </>
    ),
} satisfies Record<string, ReactNode>

export type IconName = keyof typeof ICONS

// Decorative: the text or the label beside it carries the meaning
export const Icon = ({ name, size = 20 }: { name: IconName; size?: number }) => (
    <svg
        width={size}
        height={size}
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
    >
        {ICONS[name]}
    </svg>
)
