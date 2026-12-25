const DAY_MS = 86_400_000

// Days are written as in the API, without any time zone: "2026-01-31"
export const addDays = (day: string, days: number) =>
    new Date(Date.parse(`${day}T00:00:00Z`) + days * DAY_MS).toISOString().slice(0, 10)

export const startOfMonth = (day: string) => `${day.slice(0, 7)}-01`

export const startOfPreviousMonth = (day: string) => startOfMonth(addDays(startOfMonth(day), -1))
