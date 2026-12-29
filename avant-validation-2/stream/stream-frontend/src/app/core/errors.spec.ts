import { HttpErrorResponse } from '@angular/common/http';
import { errorMessage, fieldErrors } from './errors';

const failure = (status: number, error: unknown = null) => new HttpErrorResponse({ status, error });

describe('errorMessage', () => {
  it('shows the backend detail', () =>
    expect(errorMessage(failure(409, { detail: 'Stream is not live' }))).toBe('Stream is not live'));
  it('lists field errors', () => {
    const error = failure(400, { errors: [{ field: 'title', message: 'too short' }] });
    expect(errorMessage(error)).toBe('title: too short');
    expect(fieldErrors(error)).toEqual({ title: 'too short' });
  });
  it('handles empty security responses', () => {
    expect(errorMessage(failure(401))).toContain('Log in again');
    expect(errorMessage(failure(403))).toContain('not allowed');
  });
  it('explains an unreachable service', () => expect(errorMessage(failure(502))).toContain('port 8085'));
});
