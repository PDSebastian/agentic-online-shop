import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  {
    path: '',
    title: 'Catalog · Online Shop',
    loadComponent: () =>
      import('./features/products/product-list-page').then((m) => m.ProductListPage),
  },
  {
    path: 'cart',
    title: 'Coș · Online Shop',
    canActivate: [authGuard()],
    data: { requiresAuth: true },
    loadComponent: () => import('./features/cart/cart-page').then((m) => m.CartPage),
  },
  {
    path: 'orders',
    title: 'Comenzi · Online Shop',
    canActivate: [authGuard()],
    data: { requiresAuth: true },
    loadComponent: () => import('./features/orders/orders-page').then((m) => m.OrdersPage),
  },
  {
    path: 'assistant',
    title: 'Asistent · Online Shop',
    canActivate: [authGuard()],
    data: { requiresAuth: true },
    loadComponent: () =>
      import('./features/assistant/assistant-page').then((m) => m.AssistantPage),
  },
  {
    path: 'admin/products/new',
    title: 'Produs nou · Online Shop',
    canActivate: [authGuard('PRODUCT_WRITE')],
    data: { requiresAuth: true },
    loadComponent: () =>
      import('./features/products/product-form-page').then((m) => m.ProductFormPage),
  },
  {
    path: 'admin/products/:id/edit',
    title: 'Editează produsul · Online Shop',
    canActivate: [authGuard('PRODUCT_WRITE')],
    data: { requiresAuth: true },
    loadComponent: () =>
      import('./features/products/product-form-page').then((m) => m.ProductFormPage),
  },
  {
    path: 'forbidden',
    title: 'Acces interzis · Online Shop',
    loadComponent: () => import('./features/auth/forbidden-page').then((m) => m.ForbiddenPage),
  },
  { path: '**', redirectTo: '' },
];
