import { HttpErrorResponse } from '@angular/common/http';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly detail: string,
    readonly errors: Record<string, string> = {},
  ) {
    super(detail);
  }
}

interface ProblemDetail {
  detail?: string;
  errors?: Record<string, string>;
}

export function toApiError(response: HttpErrorResponse): ApiError {
  if (response.status === 0) {
    return new ApiError(0, 'Serverul nu răspunde.');
  }
  const problem: ProblemDetail =
    typeof response.error === 'object' && response.error !== null ? response.error : {};
  return new ApiError(
    response.status,
    problem.detail ?? `Eroare ${response.status}`,
    problem.errors ?? {},
  );
}

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.detail : 'A apărut o eroare neașteptată.';
}
