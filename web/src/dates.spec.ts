import { describe, expect, it } from 'vitest'
import { addDays, ageOn, formatMoney, todayInNairobi, tripDays } from './dates'

describe('dates', () => {
  it('counts trip days inclusively', () => {
    expect(tripDays('2026-12-10', '2026-12-11')).toBe(2)
    expect(tripDays('2026-12-10', '2026-12-19')).toBe(10)
    expect(tripDays('2026-12-30', '2027-01-02')).toBe(4)
  })

  it('works out age on the start date, including the day before a birthday', () => {
    expect(ageOn('1961-12-10', '2026-12-10')).toBe(65)
    expect(ageOn('1961-12-11', '2026-12-10')).toBe(64)
    expect(ageOn('2000-02-29', '2027-02-28')).toBe(26)
    expect(ageOn('2000-02-29', '2027-03-01')).toBe(27)
  })

  it('uses the Nairobi date, which is ahead of UTC late in the evening', () => {
    expect(todayInNairobi(new Date('2026-11-30T22:00:00Z'))).toBe('2026-12-01')
  })

  it('adds days across month ends', () => {
    expect(addDays('2026-11-30', 1)).toBe('2026-12-01')
  })

  it('formats money with two decimals and thousands separators', () => {
    expect(formatMoney(5250)).toBe('KES 5,250.00')
  })
})
