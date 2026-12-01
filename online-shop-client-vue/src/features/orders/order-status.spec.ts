import { describe, expect, it } from 'vitest';
import { orderStatusLabel } from './order-status';

describe('orderStatusLabel', () => {
  it('traduce stările cunoscute și lasă neschimbate pe celelalte', () => {
    // Arrange
    const known = 'NEW';
    const unknown = 'RETURNED';

    // Act
    const label = orderStatusLabel(known);

    // Assert
    expect(label).toBe('Nouă');
    expect(orderStatusLabel(unknown)).toBe('RETURNED');
  });
});
