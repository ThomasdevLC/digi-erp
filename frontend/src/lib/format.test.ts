import { expect, test } from 'vitest'
import { centsToEuros, eurosToCents } from './format'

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
