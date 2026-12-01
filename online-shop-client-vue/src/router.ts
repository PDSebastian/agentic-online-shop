import { createRouter, createWebHistory } from 'vue-router';
import { authGuard } from '@/core/auth/auth.guard';
import { useAuth } from '@/core/auth/use-auth';

const auth = useAuth();
const suffix = ' · Online Shop';

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      meta: { title: 'Catalog' },
      component: () => import('@/features/products/ProductListPage.vue'),
    },
    {
      path: '/cart',
      meta: { title: 'Coș', requiresAuth: true },
      beforeEnter: authGuard(auth),
      component: () => import('@/features/cart/CartPage.vue'),
    },
    {
      path: '/orders',
      meta: { title: 'Comenzi', requiresAuth: true },
      beforeEnter: authGuard(auth),
      component: () => import('@/features/orders/OrdersPage.vue'),
    },
    {
      path: '/assistant',
      meta: { title: 'Asistent', requiresAuth: true },
      beforeEnter: authGuard(auth),
      component: () => import('@/features/assistant/AssistantPage.vue'),
    },
    {
      path: '/admin/products/new',
      meta: { title: 'Produs nou', requiresAuth: true },
      beforeEnter: authGuard(auth, 'PRODUCT_WRITE'),
      component: () => import('@/features/products/ProductFormPage.vue'),
    },
    {
      path: '/admin/products/:id/edit',
      meta: { title: 'Editează produsul', requiresAuth: true },
      props: true,
      beforeEnter: authGuard(auth, 'PRODUCT_WRITE'),
      component: () => import('@/features/products/ProductFormPage.vue'),
    },
    {
      path: '/forbidden',
      meta: { title: 'Acces interzis' },
      component: () => import('@/features/auth/ForbiddenPage.vue'),
    },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
});

auth.onSessionLost(() => {
  const route = router.currentRoute.value;
  if (route.meta['requiresAuth']) {
    void auth.login(route.fullPath);
  }
});

router.afterEach((to) => {
  document.title = `${String(to.meta['title'] ?? 'Online Shop')}${suffix}`;
});
