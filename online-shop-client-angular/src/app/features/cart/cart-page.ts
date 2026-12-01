import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { formatPrice } from '../../shared/format';
import { AlertDirective } from '../../shared/ui/alert';
import { ButtonDirective } from '../../shared/ui/button';
import { InputDirective } from '../../shared/ui/input';
import {
  TableCellDirective,
  TableDirective,
  TableHeadDirective,
  TableHeaderDirective,
  TableRowDirective,
} from '../../shared/ui/table';
import { OrdersApi } from '../orders/orders.api';
import { CartApi } from './cart.api';
import { Cart } from './cart.types';

@Component({
  imports: [
    AlertDirective,
    ButtonDirective,
    InputDirective,
    TableDirective,
    TableHeaderDirective,
    TableRowDirective,
    TableHeadDirective,
    TableCellDirective,
  ],
  template: `
    <div class="flex flex-col gap-4">
      <h1 class="text-2xl font-semibold">Coșul meu</h1>

      @if (error()) {
        <div appAlert variant="destructive">{{ error() }}</div>
      }

      @if (cartResource.isLoading()) {
        <p class="text-muted-foreground">Se încarcă coșul...</p>
      } @else if (cart(); as cart) {
        @if (cart.items.length === 0) {
          <p class="text-muted-foreground">Coșul este gol.</p>
        } @else {
          <div class="w-full overflow-x-auto">
            <table appTable>
              <thead appTableHeader>
                <tr appTableRow>
                  <th appTableHead>Produs</th>
                  <th appTableHead class="hidden sm:table-cell">Preț</th>
                  <th appTableHead>Cantitate</th>
                  <th appTableHead>Subtotal</th>
                  <th appTableHead><span class="sr-only">Acțiuni</span></th>
                </tr>
              </thead>
              <tbody>
                @for (item of cart.items; track item.productId) {
                  <tr appTableRow>
                    <td appTableCell class="font-medium">{{ item.name }}</td>
                    <td appTableCell class="hidden sm:table-cell">{{ price(item.unitPrice) }}</td>
                    <td appTableCell>
                      <input
                        appInput
                        #quantity
                        type="number"
                        min="1"
                        class="w-16"
                        [attr.aria-label]="'Cantitate ' + item.name"
                        [value]="item.quantity"
                        (blur)="changeQuantity(item.productId, quantity.value)"
                      />
                    </td>
                    <td appTableCell class="whitespace-nowrap">{{ price(item.lineTotal) }}</td>
                    <td appTableCell>
                      <button
                        appButton
                        variant="outline"
                        size="sm"
                        type="button"
                        [attr.aria-label]="'Șterge ' + item.name"
                        (click)="remove(item.productId)"
                      >
                        Șterge
                      </button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
          <div class="flex flex-wrap items-center justify-between gap-3">
            <p class="text-lg font-semibold">Total: {{ price(cart.total) }}</p>
            <button appButton type="button" [disabled]="ordering()" (click)="placeOrder()">
              {{ ordering() ? 'Se plasează...' : 'Plasează comanda' }}
            </button>
          </div>
        }
      }
    </div>
  `,
})
export class CartPage {
  private readonly cartApi = inject(CartApi);
  private readonly ordersApi = inject(OrdersApi);
  private readonly router = inject(Router);

  protected readonly cartResource = rxResource({ stream: () => this.cartApi.getCart() });
  private readonly updated = signal<Cart | null>(null);
  protected readonly ordering = signal(false);
  private readonly actionError = signal<string | null>(null);

  protected readonly cart = computed<Cart | null>(
    () => this.updated() ?? (this.cartResource.hasValue() ? this.cartResource.value() : null),
  );
  protected readonly error = computed(() => {
    const loadError = this.cartResource.error();
    return this.actionError() ?? (loadError ? errorMessage(loadError) : null);
  });

  protected price(value: number): string {
    return formatPrice(value);
  }

  protected async changeQuantity(productId: number, value: string): Promise<void> {
    const quantity = Number(value);
    if (!Number.isInteger(quantity) || quantity < 1) {
      return;
    }
    this.actionError.set(null);
    try {
      this.updated.set(await firstValueFrom(this.cartApi.updateItem(productId, quantity)));
    } catch (e) {
      this.actionError.set(errorMessage(e));
    }
  }

  protected async remove(productId: number): Promise<void> {
    this.actionError.set(null);
    try {
      await firstValueFrom(this.cartApi.removeItem(productId));
      this.updated.set(await firstValueFrom(this.cartApi.getCart()));
    } catch (e) {
      this.actionError.set(errorMessage(e));
    }
  }

  protected async placeOrder(): Promise<void> {
    this.ordering.set(true);
    this.actionError.set(null);
    try {
      await firstValueFrom(this.ordersApi.placeOrder());
      await this.router.navigateByUrl('/orders');
    } catch (e) {
      this.actionError.set(errorMessage(e));
    } finally {
      this.ordering.set(false);
    }
  }
}
