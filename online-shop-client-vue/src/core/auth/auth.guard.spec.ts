import { describe, expect, it, vi } from 'vitest';
import type { NavigationGuardWithThis, RouteLocationNormalized } from 'vue-router';
import type { User } from '@/features/auth/auth.types';
import { authGuard, type GuardAuth } from './auth.guard';

function stubAuth(
  user: User | null,
  authenticated = user !== null,
  authFailed = false,
): GuardAuth & { login: ReturnType<typeof vi.fn> } {
  return {
    authFailed: { value: authFailed },
    authenticated: { value: authenticated },
    user: { value: user },
    login: vi.fn(async () => undefined),
    can: (authority) => user?.authorities.includes(authority) ?? false,
  };
}

function run(guard: ReturnType<typeof authGuard>, fullPath: string) {
  const to = { fullPath } as RouteLocationNormalized;
  const handler = guard as NavigationGuardWithThis<undefined>;
  return handler.call(undefined, to, to, () => undefined);
}

const customer: User = {
  id: '2',
  email: 'ana@example.com',
  fullName: 'Ana',
  roles: ['CUSTOMER'],
  authorities: ['CART_MANAGE'],
};

const admin: User = {
  id: '1',
  email: 'admin@example.com',
  fullName: 'Admin',
  roles: ['ADMIN'],
  authorities: ['PRODUCT_WRITE'],
};

describe('authGuard', () => {
  it('trimite vizitatorul la login cu ruta cerută și blochează navigarea', async () => {
    // Arrange
    const auth = stubAuth(null);

    // Act
    const result = await run(authGuard(auth), '/cart');

    // Assert
    expect(result).toBe(false);
    expect(auth.login).toHaveBeenCalledWith('/cart');
  });

  it('nu pornește alt login după o autentificare eșuată', async () => {
    // Arrange
    const auth = stubAuth(null, false, true);

    // Act
    const result = await run(authGuard(auth), '/cart');

    // Assert
    expect(result).toBe(false);
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('lasă să treacă utilizatorul cu permisiunea cerută', async () => {
    // Arrange
    const auth = stubAuth(admin);

    // Act
    const result = await run(authGuard(auth, 'PRODUCT_WRITE'), '/admin/products/new');

    // Assert
    expect(result).toBe(true);
  });

  it('trimite la pagina de acces interzis utilizatorul fără permisiune', async () => {
    // Arrange
    const auth = stubAuth(customer);

    // Act
    const result = await run(authGuard(auth, 'PRODUCT_WRITE'), '/admin/products/new');

    // Assert
    expect(result).toBe('/forbidden');
  });

  it('trimite la catalog când profilul nu s-a încărcat', async () => {
    // Arrange
    const auth = stubAuth(null, true);

    // Act
    const result = await run(authGuard(auth), '/orders');

    // Assert
    expect(result).toBe('/');
  });
});
