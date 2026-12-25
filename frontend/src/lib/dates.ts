const DAY_MS = 86_400_000

// Days are written as in the API, without any time zone: "2026-01-31"
export const addDays = (day: string, days: number) =>
    new Date(Date.parse(`${day}T00:00:00Z`) + days * DAY_MS).toISOString().slice(0, 10)

export const startOfMonth = (day: string) => `${day.slice(0, 7)}-01`

export const startOfPreviousMonth = (day: string) => startOfMonth(addDays(startOfMonth(day), -1))

export const startOfWeek = (day: string) => {
    const daysSinceMonday = (new Date(`${day}T00:00:00Z`).getUTCDay() + 6) % 7
    return addDays(day, -daysSinceMonday)
}

// Twelve months ending on this day, included
export function lastTwelveMonths(day: string) {
    const [year, month, date] = day.split('-').map(Number)
    const sameDayLastYear = new Date(Date.UTC(year - 1, month - 1, date)).toISOString().slice(0, 10)
    // The 29th of February already gives the 1st of March
    const start =
        sameDayLastYear.slice(5) === day.slice(5) ? addDays(sameDayLastYear, 1) : sameDayLastYear
    return { start, end: day }
}
