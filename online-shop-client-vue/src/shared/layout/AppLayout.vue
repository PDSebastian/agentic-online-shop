<script setup lang="ts">
import { computed } from 'vue';
import { RouterLink, RouterView } from 'vue-router';
import { useAuth } from '@/core/auth/use-auth';
import UiAlert from '@/shared/ui/UiAlert.vue';
import UiButton from '@/shared/ui/UiButton.vue';

const auth = useAuth();
const isAdmin = computed(() => auth.can('PRODUCT_WRITE'));
const linkClass = 'rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted';
const activeClass = 'bg-muted text-primary';
</script>

<template>
  <div class="min-h-screen">
    <header class="border-b border-border">
      <div class="mx-auto flex max-w-6xl flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3">
        <span class="text-lg font-bold text-primary">Online Shop</span>
        <nav class="order-last flex w-full flex-wrap gap-1 sm:order-none sm:w-auto sm:flex-1" aria-label="Principal">
          <RouterLink :class="linkClass" :active-class="activeClass" to="/">Catalog</RouterLink>
          <RouterLink :class="linkClass" :active-class="activeClass" to="/cart">Coș</RouterLink>
          <RouterLink :class="linkClass" :active-class="activeClass" to="/orders">Comenzi</RouterLink>
          <RouterLink :class="linkClass" :active-class="activeClass" to="/assistant">Asistent</RouterLink>
          <RouterLink v-if="isAdmin" :class="linkClass" :active-class="activeClass" to="/admin/products/new">
            Admin
          </RouterLink>
        </nav>
        <div class="ml-auto flex items-center gap-2 sm:ml-0">
          <template v-if="auth.user.value">
            <span class="text-sm text-muted-foreground">{{ auth.user.value.fullName }}</span>
            <UiButton variant="outline" size="sm" type="button" @click="auth.logout()">Ieși din cont</UiButton>
          </template>
          <template v-else>
            <UiButton variant="outline" size="sm" type="button" @click="auth.register()">Creează cont</UiButton>
            <UiButton size="sm" type="button" @click="auth.login()">Autentificare</UiButton>
          </template>
        </div>
      </div>
    </header>
    <main class="mx-auto max-w-6xl px-4 py-6">
      <UiAlert v-if="auth.authFailed.value" variant="destructive" class="mb-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <span>Autentificarea a eșuat.</span>
          <UiButton variant="outline" size="sm" type="button" @click="auth.login()">Încearcă din nou</UiButton>
        </div>
      </UiAlert>
      <UiAlert v-if="auth.profileError.value" variant="destructive" class="mb-4">
        {{ auth.profileError.value }}
      </UiAlert>
      <RouterView />
    </main>
  </div>
</template>
