import { describe, expect, it } from 'vitest';
import { formatPrice } from './format';

describe('formatPrice', () => {
  it('formatează cu separator de mii, două zecimale și moneda', () => {
    // Arrange
    const value = 4500;

    // Act
    const result = formatPrice(value);

    // Assert
    expect(result).toBe('4.500,00 lei');
  });
});
