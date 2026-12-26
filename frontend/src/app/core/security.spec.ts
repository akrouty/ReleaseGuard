import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse, HttpRequest, HttpResponse } from '@angular/common/http';
import { ActivatedRouteSnapshot, Router } from '@angular/router';
import { firstValueFrom, of, throwError } from 'rxjs';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import { AuthService } from './auth.service';
import { authGuard, roleGuard } from './guards';
import { gatewayInterceptor } from './gateway.interceptor';

describe('Protection du frontend', () => {
  const auth = { authenticated: vi.fn(), hasAnyRole: vi.fn(), refresh: vi.fn(), endLocalSession: vi.fn() };
  const router = { createUrlTree: vi.fn(path => path), navigate: vi.fn() };
  beforeEach(() => {
    vi.resetAllMocks();
    TestBed.configureTestingModule({ providers: [
      { provide: AuthService, useValue: auth }, { provide: Router, useValue: router }
    ] });
  });

  it('redirige les visiteurs et refuse les rôles absents', () => {
    auth.authenticated.mockReturnValue(false);
    auth.hasAnyRole.mockReturnValue(false);
    const route = { data: { roles: ['ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const result = TestBed.runInInjectionContext(() => authGuard(route, {} as never));
    expect(result).toEqual(['/login']);
    expect(TestBed.runInInjectionContext(() => roleGuard(route, {} as never))).toEqual(['/forbidden']);
  });

  it('ajoute le JWT uniquement au proxy Gateway', async () => {
    auth.refresh.mockResolvedValue('test-token');
    const next = vi.fn(() => of(new HttpResponse()));
    await firstValueFrom(TestBed.runInInjectionContext(() => gatewayInterceptor(new HttpRequest('GET', '/gateway/application-service/api/applications'), next)));
    const sent = (next.mock.calls as unknown as [HttpRequest<unknown>][])[0][0];
    expect(sent.headers.get('Authorization')).toBe('Bearer test-token');
    const external = new HttpRequest('GET', 'https://example.invalid/');
    await firstValueFrom(TestBed.runInInjectionContext(() => gatewayInterceptor(external, next)));
    expect((next.mock.calls as unknown as [HttpRequest<unknown>][])[1][0].headers.has('Authorization')).toBe(false);
  });

  it.each([[401, '/login'], [403, '/forbidden']])('traite HTTP %s', async (status, path) => {
    auth.refresh.mockResolvedValue('test-token');
    const next = () => throwError(() => new HttpErrorResponse({ status }));
    const result = TestBed.runInInjectionContext(() => gatewayInterceptor(new HttpRequest('GET', '/gateway/test'), next));
    await expect(firstValueFrom(result)).rejects.toBeInstanceOf(HttpErrorResponse);
    expect(router.navigate).toHaveBeenCalledWith([path], ...status === 401 ? [{ queryParams: { expired: '1' } }] : []);
  });
});
