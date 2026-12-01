import { Injector, runInInjectionContext, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { User } from '../../features/auth/auth.types';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';

class StubAuthService extends AuthService {
  readonly authenticated = signal(false);
  readonly user = signal<User | null>(null);
  readonly profileError = signal<string | null>(null);
  readonly authFailed = signal(false);
  readonly login = vi.fn(async () => undefined);

  readonly init = vi.fn(async () => undefined);
  async getToken(): Promise<string | null> {
    return null;
  }
  readonly register = vi.fn(async () => undefined);
  readonly logout = vi.fn(async () => undefined);
}

function runGuard(guard: ReturnType<typeof authGuard>, url: string) {
  const state = { url } as RouterStateSnapshot;
  return runInInjectionContext(TestBed.inject(Injector), () =>
    guard({} as ActivatedRouteSnapshot, state),
  );
}

describe('authGuard', () => {
  let auth: StubAuthService;

  beforeEach(() => {
    auth = new StubAuthService();
    TestBed.configureTestingModule({ providers: [{ provide: AuthService, useValue: auth }] });
  });

  it('trimite vizitatorul la login cu ruta cerută și blochează navigarea', async () => {
    // Arrange
    const guard = authGuard();

    // Act
    const result = await runGuard(guard, '/cart');

    // Assert
    expect(result).toBe(false);
    expect(auth.login).toHaveBeenCalledWith('/cart');
  });

  it('nu pornește alt login după o autentificare eșuată', async () => {
    // Arrange
    auth.authFailed.set(true);

    // Act
    const result = await runGuard(authGuard(), '/cart');

    // Assert
    expect(result).toBe(false);
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('lasă să treacă utilizatorul cu permisiunea cerută', async () => {
    // Arrange
    auth.authenticated.set(true);
    auth.user.set({
      id: '1',
      email: 'admin@example.com',
      fullName: 'Admin',
      roles: ['ADMIN'],
      authorities: ['PRODUCT_WRITE'],
    });

    // Act
    const result = await runGuard(authGuard('PRODUCT_WRITE'), '/admin/products/new');

    // Assert
    expect(result).toBe(true);
  });

  it('trimite la pagina de acces interzis utilizatorul fără permisiune', async () => {
    // Arrange
    auth.authenticated.set(true);
    auth.user.set({
      id: '2',
      email: 'ana@example.com',
      fullName: 'Ana',
      roles: ['CUSTOMER'],
      authorities: ['CART_MANAGE'],
    });

    // Act
    const result = await runGuard(authGuard('PRODUCT_WRITE'), '/admin/products/new');

    // Assert
    expect(result).toBeInstanceOf(UrlTree);
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/forbidden');
  });
});
