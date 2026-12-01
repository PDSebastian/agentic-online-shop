import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AlertDirective } from '../ui/alert';
import { ButtonDirective } from '../ui/button';

@Component({
  selector: 'app-layout',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, AlertDirective, ButtonDirective],
  template: `
    <div class="min-h-screen">
      <header class="border-b border-border">
        <div class="mx-auto flex max-w-6xl flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3">
          <span class="text-lg font-bold text-primary">Online Shop</span>
          <nav
            class="order-last flex w-full flex-wrap gap-1 sm:order-none sm:w-auto sm:flex-1"
            aria-label="Principal"
          >
            <a
              class="rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted"
              routerLink="/"
              routerLinkActive="bg-muted text-primary"
              [routerLinkActiveOptions]="{ exact: true }"
              >Catalog</a
            >
            <a
              class="rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted"
              routerLink="/cart"
              routerLinkActive="bg-muted text-primary"
              >Coș</a
            >
            <a
              class="rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted"
              routerLink="/orders"
              routerLinkActive="bg-muted text-primary"
              >Comenzi</a
            >
            <a
              class="rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted"
              routerLink="/assistant"
              routerLinkActive="bg-muted text-primary"
              >Asistent</a
            >
            @if (isAdmin()) {
              <a
                class="rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted"
                routerLink="/admin/products/new"
                routerLinkActive="bg-muted text-primary"
                >Admin</a
              >
            }
          </nav>
          <div class="ml-auto flex items-center gap-2 sm:ml-0">
            @if (auth.user(); as user) {
              <span class="text-sm text-muted-foreground">{{ user.fullName }}</span>
              <button appButton variant="outline" size="sm" type="button" (click)="auth.logout()">
                Ieși din cont
              </button>
            } @else {
              <button appButton variant="outline" size="sm" type="button" (click)="auth.register()">
                Creează cont
              </button>
              <button appButton size="sm" type="button" (click)="auth.login()">Autentificare</button>
            }
          </div>
        </div>
      </header>
      <main class="mx-auto max-w-6xl px-4 py-6">
        @if (auth.authFailed()) {
          <div appAlert variant="destructive" class="mb-4">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <span>Autentificarea a eșuat.</span>
              <button appButton variant="outline" size="sm" type="button" (click)="auth.login()">
                Încearcă din nou
              </button>
            </div>
          </div>
        }
        @if (auth.profileError(); as message) {
          <div appAlert variant="destructive" class="mb-4">{{ message }}</div>
        }
        <router-outlet />
      </main>
    </div>
  `,
})
export class AppLayout {
  protected readonly auth = inject(AuthService);
  protected readonly isAdmin = computed(() => this.auth.can('PRODUCT_WRITE'));
}
