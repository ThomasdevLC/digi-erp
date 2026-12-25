const CENTS_PER_EURO = 100
const MM3_PER_CM3 = 1000

export const formatNumber = (value: number) => value.toLocaleString('fr-FR')

export const formatVolume = (mm3: number) => formatNumber(mm3 / MM3_PER_CM3)

export const formatEuros = (cents: number) =>
    (cents / CENTS_PER_EURO).toLocaleString('fr-FR', { style: 'currency', currency: 'EUR' })

export const formatDate = (date: string) =>
    new Date(date).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })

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
