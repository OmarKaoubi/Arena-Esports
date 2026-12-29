import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../core/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  async function send(url: string, token: string | null) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { token: () => Promise.resolve(token) } },
      ],
    });
    TestBed.inject(HttpClient).get(url).subscribe();
    await new Promise((resolve) => setTimeout(resolve));
    return TestBed.inject(HttpTestingController).expectOne(url).request.headers.get('Authorization');
  }

  it('adds the token to API calls', async () => expect(await send('/api/streams', 'abc')).toBe('Bearer abc'));
  it('sends nothing when logged out', async () => expect(await send('/api/streams', null)).toBeNull());
  it('never sends the token to another host', async () =>
    expect(await send('https://example.com/api/streams', 'abc')).toBeNull());
});
