import { HttpErrorResponse } from '@angular/common/http';
import { ApiError, errorMessage, toApiError } from './api-error';

describe('toApiError', () => {
  it('păstrează detail și erorile pe câmp de la un 400', () => {
    // Arrange
    const response = new HttpErrorResponse({
      status: 400,
      error: { detail: 'Validation failed', errors: { name: 'must not be blank' } },
    });

    // Act
    const error = toApiError(response);

    // Assert
    expect(error.status).toBe(400);
    expect(error.detail).toBe('Validation failed');
    expect(error.errors).toEqual({ name: 'must not be blank' });
  });

  it('folosește un mesaj implicit când serverul nu răspunde', () => {
    // Arrange
    const response = new HttpErrorResponse({ status: 0 });

    // Act
    const error = toApiError(response);

    // Assert
    expect(errorMessage(error)).toBe('Serverul nu răspunde.');
  });

  it('afișează mesajul generic pentru erori care nu vin de la API', () => {
    // Arrange
    const error = new Error('boom');

    // Act
    const message = errorMessage(error);

    // Assert
    expect(message).toBe('A apărut o eroare neașteptată.');
    expect(new ApiError(409, 'Conflict').detail).toBe('Conflict');
  });
});
