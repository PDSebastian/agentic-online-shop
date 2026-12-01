import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';
import { AlertDirective } from '../../shared/ui/alert';
import { ButtonDirective } from '../../shared/ui/button';
import { ConfirmDialogComponent } from '../../shared/ui/confirm-dialog';
import { InputDirective } from '../../shared/ui/input';
import { SelectDirective } from '../../shared/ui/select';
import { CartApi } from '../cart/cart.api';
import { ProductCardComponent } from './product-card';
import { ProductsApi } from './products.api';
import { Product, ProductQuery } from './products.types';

const sortOptions = [
  { value: 'name,asc', label: 'Nume (A-Z)' },
  { value: 'name,desc', label: 'Nume (Z-A)' },
  { value: 'price,asc', label: 'Preț crescător' },
  { value: 'price,desc', label: 'Preț descrescător' },
  { value: 'createdAt,desc', label: 'Cele mai noi' },
];

@Component({
  imports: [
    ReactiveFormsModule,
    RouterLink,
    AlertDirective,
    ButtonDirective,
    ConfirmDialogComponent,
    InputDirective,
    SelectDirective,
    ProductCardComponent,
  ],
  template: `
    <div class="flex flex-col gap-4">
      <div class="flex flex-wrap items-center justify-between gap-2">
        <h1 class="text-2xl font-semibold">Catalog</h1>
        @if (isAdmin()) {
          <a appButton routerLink="/admin/products/new">Produs nou</a>
        }
      </div>

      <div class="flex flex-wrap gap-2">
        <form (ngSubmit)="search()" [formGroup]="searchForm" class="flex flex-1 gap-2 sm:max-w-sm">
          <input
            appInput
            class="w-full"
            aria-label="Caută"
            placeholder="Caută produse..."
            formControlName="text"
          />
          <button appButton variant="outline" type="submit">Caută</button>
        </form>
        <select
          appSelect
          #categorySelect
          aria-label="Categorie"
          (change)="changeQuery({ categoryId: categorySelect.value })"
        >
          <option value="">Toate categoriile</option>
          @for (category of categories.value() ?? []; track category.id) {
            <option [value]="category.id">{{ category.name }}</option>
          }
        </select>
        <select
          appSelect
          #sortSelect
          aria-label="Sortare"
          (change)="changeSort(sortSelect.value)"
        >
          @for (option of sortOptions; track option.value) {
            <option [value]="option.value">{{ option.label }}</option>
          }
        </select>
      </div>

      @if (message()) {
        <div appAlert>{{ message() }}</div>
      }
      @if (error()) {
        <div appAlert variant="destructive">{{ error() }}</div>
      }

      @if (products.isLoading()) {
        <p class="text-muted-foreground">Se încarcă produsele...</p>
      } @else if (!error() && items().length === 0) {
        <p class="text-muted-foreground">Nu am găsit niciun produs.</p>
      }

      @if (!products.isLoading() && items().length > 0) {
        <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          @for (product of items(); track product.id) {
            <app-product-card
              [product]="product"
              [isAdmin]="isAdmin()"
              (addToCart)="addToCart($event)"
              (remove)="toDelete.set($event)"
            />
          }
        </div>
      }

      @if (totalPages() > 1) {
        <div class="flex items-center justify-center gap-3">
          <button
            appButton
            variant="outline"
            size="sm"
            type="button"
            [disabled]="query().page === 0"
            (click)="changePage(query().page - 1)"
          >
            Înapoi
          </button>
          <span class="text-sm">Pagina {{ query().page + 1 }} din {{ totalPages() }}</span>
          <button
            appButton
            variant="outline"
            size="sm"
            type="button"
            [disabled]="query().page + 1 >= totalPages()"
            (click)="changePage(query().page + 1)"
          >
            Înainte
          </button>
        </div>
      }

      <app-confirm-dialog
        [open]="toDelete() !== null"
        title="Ștergi produsul?"
        [description]="'„' + (toDelete()?.name ?? '') + '” va fi șters definitiv.'"
        confirmLabel="Șterge"
        (confirmed)="confirmDelete()"
        (cancelled)="toDelete.set(null)"
      />
    </div>
  `,
})
export class ProductListPage {
  private readonly productsApi = inject(ProductsApi);
  private readonly cartApi = inject(CartApi);
  private readonly auth = inject(AuthService);

  protected readonly sortOptions = sortOptions;
  protected readonly searchForm = new FormGroup({
    text: new FormControl('', { nonNullable: true }),
  });

  protected readonly query = signal<ProductQuery>({
    categoryId: '',
    search: '',
    sort: 'name',
    direction: 'asc',
    page: 0,
  });
  protected readonly message = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly toDelete = signal<Product | null>(null);

  protected readonly categories = rxResource({
    stream: () => this.productsApi.getCategories(),
  });
  protected readonly products = rxResource({
    params: () => this.query(),
    stream: ({ params }) => this.productsApi.getProducts(params),
  });

  protected readonly items = computed(() =>
    this.products.hasValue() ? this.products.value().content : [],
  );
  protected readonly totalPages = computed(() =>
    this.products.hasValue() ? this.products.value().totalPages : 0,
  );
  protected readonly isAdmin = computed(() => this.auth.can('PRODUCT_WRITE'));
  protected readonly error = computed(() => {
    const loadError = this.products.error() ?? this.categories.error();
    return this.actionError() ?? (loadError ? errorMessage(loadError) : null);
  });

  protected changeQuery(changes: Partial<ProductQuery>): void {
    this.actionError.set(null);
    this.query.update((query) => ({ ...query, page: 0, ...changes }));
  }

  protected changePage(page: number): void {
    this.query.update((query) => ({ ...query, page }));
  }

  protected changeSort(value: string): void {
    const [sort = 'name', direction = 'asc'] = value.split(',');
    this.changeQuery({ sort, direction });
  }

  protected search(): void {
    this.changeQuery({ search: this.searchForm.controls.text.value });
  }

  protected async addToCart(product: Product): Promise<void> {
    if (!this.auth.authenticated()) {
      await this.auth.login('/');
      return;
    }
    this.message.set(null);
    this.actionError.set(null);
    try {
      await firstValueFrom(this.cartApi.addToCart(product.id, 1));
      this.message.set(`„${product.name}” a fost adăugat în coș.`);
    } catch (e) {
      this.actionError.set(errorMessage(e));
    }
  }

  protected async confirmDelete(): Promise<void> {
    const product = this.toDelete();
    if (!product) {
      return;
    }
    this.toDelete.set(null);
    try {
      await firstValueFrom(this.productsApi.deleteProduct(product.id));
      this.products.reload();
    } catch (e) {
      this.actionError.set(errorMessage(e));
    }
  }
}
