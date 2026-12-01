import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { errorMessage } from '../../core/api/api-error';
import { formatDate, formatPrice } from '../../shared/format';
import { AlertDirective } from '../../shared/ui/alert';
import { BadgeDirective } from '../../shared/ui/badge';
import { CardContentDirective, CardDirective, CardTitleDirective } from '../../shared/ui/card';
import { OrdersApi } from './orders.api';

const statusLabels: Record<string, string> = {
  NEW: 'Nouă',
  PAID: 'Plătită',
  SHIPPED: 'Expediată',
  CANCELLED: 'Anulată',
};

@Component({
  imports: [AlertDirective, BadgeDirective, CardDirective, CardTitleDirective, CardContentDirective],
  template: `
    <div class="flex flex-col gap-4">
      <h1 class="text-2xl font-semibold">Comenzile mele</h1>

      @if (error()) {
        <div appAlert variant="destructive">{{ error() }}</div>
      }

      @if (ordersResource.isLoading()) {
        <p class="text-muted-foreground">Se încarcă comenzile...</p>
      } @else if (ordersResource.hasValue()) {
        @if (ordersResource.value().length === 0) {
          <p class="text-muted-foreground">Nu ai nicio comandă.</p>
        }
        @for (order of ordersResource.value(); track order.id) {
          <article appCard [attr.aria-label]="'Comanda ' + order.id">
            <div class="flex flex-wrap items-center justify-between gap-1 p-4">
              <h2 appCardTitle>Comanda #{{ order.id }} · {{ date(order.createdAt) }}</h2>
              <span appBadge>{{ status(order.status) }}</span>
            </div>
            <div appCardContent>
              <ul class="flex flex-col gap-1 text-sm">
                @for (item of order.items; track item.productName + item.unitPrice) {
                  <li class="flex justify-between gap-2">
                    <span>{{ item.productName }} × {{ item.quantity }}</span>
                    <span>{{ price(item.lineTotal) }}</span>
                  </li>
                }
              </ul>
              <p class="mt-3 font-semibold">Total: {{ price(order.total) }}</p>
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class OrdersPage {
  private readonly api = inject(OrdersApi);

  protected readonly ordersResource = rxResource({ stream: () => this.api.getOrders() });
  protected readonly error = computed(() => {
    const loadError = this.ordersResource.error();
    return loadError ? errorMessage(loadError) : null;
  });

  protected price(value: number): string {
    return formatPrice(value);
  }

  protected date(value: string): string {
    return formatDate(value);
  }

  protected status(value: string): string {
    return statusLabels[value] ?? value;
  }
}
