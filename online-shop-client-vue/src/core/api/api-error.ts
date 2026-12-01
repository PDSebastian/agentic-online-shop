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

export function toApiError(status: number, body: unknown): ApiError {
  if (status === 0) {
    return new ApiError(0, 'Serverul nu răspunde.');
  }
  const problem: ProblemDetail = typeof body === 'object' && body !== null ? body : {};
  return new ApiError(status, problem.detail ?? `Eroare ${status}`, problem.errors ?? {});
}

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.detail : 'A apărut o eroare neașteptată.';
}
