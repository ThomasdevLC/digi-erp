const CENTS_PER_EURO = 100
const MM3_PER_CM3 = 1000

export const formatNumber = (value: number) => value.toLocaleString('fr-FR')

export const formatVolume = (mm3: number) => formatNumber(mm3 / MM3_PER_CM3)

export const formatEuros = (cents: number) =>
    (cents / CENTS_PER_EURO).toLocaleString('fr-FR', { style: 'currency', currency: 'EUR' })

export const formatDate = (date: string) =>
    new Date(date).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })

// Only the two largest units matter: "2 j 3 h", "3 h 5 min"
export function formatDuration(seconds: number): string {
    const minutes = Math.floor(seconds / 60)
    if (minutes < 1) return 'moins d’une minute'

    const units = [
        [Math.floor(minutes / 1440), 'j'],
        [Math.floor(minutes / 60) % 24, 'h'],
        [minutes % 60, 'min'],
    ] as const
    const first = units.findIndex(([value]) => value > 0)
    return units
        .slice(first, first + 2)
        .filter(([value]) => value > 0)
        .map(([value, unit]) => `${formatNumber(value)} ${unit}`)
        .join(' ')
}

// Day in Paris, as expected by date fields: "2026-01-31"
export const toParisDay = (date: Date) =>
    new Intl.DateTimeFormat('sv-SE', { timeZone: 'Europe/Paris' }).format(date)

// "2026-01-31" gives "31/01/2026"
export const formatDay = (day: string) => day.split('-').reverse().join('/')

// "2026-01" gives "janvier 2026"
export const formatMonth = (month: string) =>
    new Date(`${month}-01T00:00:00Z`).toLocaleDateString('fr-FR', {
        month: 'long',
        year: 'numeric',
        timeZone: 'UTC',
    })

export const formatGap = (gap: number) => (gap > 0 ? `+${formatNumber(gap)}` : formatNumber(gap))

// Amounts go from text to cents without any decimal calculation
export function eurosToCents(euros: string): number | null {
    const match = /^(\d{1,7})(?:[.,](\d{1,2}))?$/.exec(euros.trim())
    return match ? Number(match[1] + (match[2] ?? '').padEnd(2, '0')) : null
}

export function centsToEuros(cents: number): string {
    const digits = String(cents).padStart(3, '0')
    return `${digits.slice(0, -2)},${digits.slice(-2)}`
}

interface PostalAddress {
    streetNumber: string
    streetName: string
    addition1: string | null
    addition2: string | null
    addition3: string | null
    townName: string
    postalCode: string
}

export const formatAddress = (address: PostalAddress) =>
    [
        `${address.streetNumber} ${address.streetName}`,
        address.addition1,
        address.addition2,
        address.addition3,
        `${address.postalCode} ${address.townName}`,
    ]
        .filter(Boolean)
        .join(', ')
