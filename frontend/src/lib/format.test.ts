import { expect, test } from 'vitest'
import { centsToEuros, eurosToCents, formatDuration, toParisDay } from './format'

test.each([
    ['12,90', 1290],
    ['12.9', 1290],
    ['0,05', 5],
    ['19,99', 1999],
    [' 7 ', 700],
    ['1,234', null],
    ['-1', null],
    ['', null],
])('reads %s euros as %s cents', (euros, cents) => {
    expect(eurosToCents(euros)).toBe(cents)
})

test.each([
    [0, '0,00'],
    [5, '0,05'],
    [1290, '12,90'],
])('writes %s cents as %s euros', (cents, euros) => {
    expect(centsToEuros(cents)).toBe(euros)
})

test.each([
    [0, 'moins d’une minute'],
    [59, 'moins d’une minute'],
    [60, '1 min'],
    [3 * 3600 + 5 * 60, '3 h 5 min'],
    [2 * 86_400 + 3 * 3600 + 59 * 60, '2 j 3 h'],
    [86_400 + 59 * 60, '1 j'],
])('formats a delay of %i seconds', (seconds, expected) => {
    expect(formatDuration(seconds)).toBe(expected)
})

test('uses the day in Paris', () => {
    expect(toParisDay(new Date('2026-01-31T22:59:59Z'))).toBe('2026-01-31')
    expect(toParisDay(new Date('2026-01-31T23:00:00Z'))).toBe('2026-02-01')
})
