import { HttpErrorResponse } from '@angular/common/http';

interface Problem { detail?: string; errors?: { field: string; message: string }[]; }

/** Turns a backend ProblemDetail (or an empty security response) into one readable sentence. */
export function errorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Something went wrong. Try again.';
  const problem = (error.error ?? {}) as Problem;
  if (problem.errors?.length) return problem.errors.map((e) => `${e.field}: ${e.message}`).join(', ');
  if (error.status === 401) return 'Your session has ended. Log in again.';
  if (error.status === 403) return problem.detail ?? 'Your account is not allowed to do this.';
  if (error.status === 0 || error.status >= 500) {
    return 'The stream service is not responding. Check that it is running on port 8085.';
  }
  return problem.detail ?? 'The request failed.';
}

export function fieldErrors(error: unknown): Record<string, string> {
  const problem = error instanceof HttpErrorResponse ? (error.error as Problem | null) : null;
  return Object.fromEntries((problem?.errors ?? []).map((e) => [e.field, e.message]));
}
