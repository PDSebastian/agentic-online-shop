import { describe, expect, it } from 'vitest'
import { formatDate, formatPrice } from './format'

describe('formatPrice', () => {
  it('formatează cu separator de mii, două zecimale și moneda', () => {
    // Arrange
    const value = 4500

    // Act
    const result = formatPrice(value)

    // Assert
    expect(result).toBe('4.500,00 lei')
  })

  it('completează zecimalele lipsă', () => {
    // Arrange
    const value = 120.5

    // Act
    const result = formatPrice(value)

    // Assert
    expect(result).toBe('120,50 lei')
  })
})

describe('formatDate', () => {
  it('afișează data și ora în formatul ro-RO', () => {
    // Arrange
    const value = '2026-11-26T12:30:00Z'

    // Act
    const result = formatDate(value)

    // Assert
    expect(result).toBe(new Date(value).toLocaleString('ro-RO'))
    expect(result).toMatch(/2026/)
  })
})
