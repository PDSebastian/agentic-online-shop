import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { ApiError, errorMessage } from '../../core/api/api-error';
import { AlertDirective } from '../../shared/ui/alert';
import { ButtonDirective } from '../../shared/ui/button';
import {
  CardContentDirective,
  CardDirective,
  CardHeaderDirective,
  CardTitleDirective,
} from '../../shared/ui/card';
import { InputDirective } from '../../shared/ui/input';
import { LabelDirective } from '../../shared/ui/label';
import { SelectDirective } from '../../shared/ui/select';
import { ProductsApi } from './products.api';
import { Product, ProductRequest } from './products.types';

@Component({
  imports: [
    ReactiveFormsModule,
    AlertDirective,
    ButtonDirective,
    CardDirective,
    CardHeaderDirective,
    CardTitleDirective,
    CardContentDirective,
    InputDirective,
    LabelDirective,
    SelectDirective,
  ],
  template: `
    @if (loading()) {
      <p class="text-muted-foreground">Se încarcă...</p>
    } @else {
      <section appCard class="mx-auto max-w-xl">
        <div appCardHeader>
          <h1 appCardTitle class="text-xl">{{ id() ? 'Editează produsul' : 'Produs nou' }}</h1>
        </div>
        <div appCardContent>
          <form [formGroup]="form" (ngSubmit)="submit()" class="flex flex-col gap-4" novalidate>
            <div class="flex flex-col gap-1.5">
              <label appLabel for="name">Nume</label>
              <input appInput class="w-full" id="name" formControlName="name" />
              @if (fieldErrors()['name']; as message) {
                <p class="text-sm text-destructive">{{ message }}</p>
              }
            </div>
            <div class="flex flex-col gap-1.5">
              <label appLabel for="description">Descriere</label>
              <input appInput class="w-full" id="description" formControlName="description" />
              @if (fieldErrors()['description']; as message) {
                <p class="text-sm text-destructive">{{ message }}</p>
              }
            </div>
            <div class="grid grid-cols-2 gap-4">
              <div class="flex flex-col gap-1.5">
                <label appLabel for="price">Preț (lei)</label>
                <input
                  appInput
                  class="w-full"
                  id="price"
                  type="number"
                  step="0.01"
                  formControlName="price"
                />
                @if (fieldErrors()['price']; as message) {
                  <p class="text-sm text-destructive">{{ message }}</p>
                }
              </div>
              <div class="flex flex-col gap-1.5">
                <label appLabel for="stock">Stoc</label>
                <input appInput class="w-full" id="stock" type="number" formControlName="stock" />
                @if (fieldErrors()['stock']; as message) {
                  <p class="text-sm text-destructive">{{ message }}</p>
                }
              </div>
            </div>
            <div class="flex flex-col gap-1.5">
              <label appLabel for="categoryId">Categorie</label>
              <select appSelect id="categoryId" formControlName="categoryId">
                <option value="">Alege categoria</option>
                @for (category of categories(); track category.id) {
                  <option [value]="category.id">{{ category.name }}</option>
                }
              </select>
              @if (fieldErrors()['categoryId']; as message) {
                <p class="text-sm text-destructive">{{ message }}</p>
              }
            </div>
            @if (error()) {
              <div appAlert variant="destructive">{{ error() }}</div>
            }
            <div class="flex gap-2">
              <button appButton type="submit" [disabled]="submitting()">
                {{ submitting() ? 'Se salvează...' : 'Salvează' }}
              </button>
              <button appButton variant="outline" type="button" (click)="cancel()">Anulează</button>
            </div>
          </form>
        </div>
      </section>
    }
  `,
})
export class ProductFormPage {
  private readonly api = inject(ProductsApi);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly id = input<string>();

  protected readonly form = this.fb.group({
    name: '',
    description: '',
    price: this.fb.control<number | null>(null),
    stock: this.fb.control<number | null>(null),
    categoryId: '',
  });

  protected readonly submitting = signal(false);
  protected readonly submitError = signal<string | null>(null);
  protected readonly fieldErrors = signal<Record<string, string>>({});

  private readonly data = rxResource({
    params: () => ({ id: this.id() }),
    stream: ({ params }) =>
      forkJoin({
        categories: this.api.getCategories(),
        product: params.id ? this.api.getProduct(params.id) : of(null),
      }),
  });

  protected readonly loading = computed(() => this.data.isLoading());
  protected readonly categories = computed(() =>
    this.data.hasValue() ? this.data.value().categories : [],
  );
  protected readonly error = computed(() => {
    const loadError = this.data.error();
    return this.submitError() ?? (loadError ? errorMessage(loadError) : null);
  });

  constructor() {
    effect(() => {
      if (!this.data.hasValue()) {
        return;
      }
      const product = this.data.value().product;
      if (product) {
        untracked(() => this.fill(product));
      }
    });
  }

  private fill(product: Product): void {
    this.form.setValue({
      name: product.name,
      description: product.description,
      price: product.price,
      stock: product.stock,
      categoryId: String(product.category.id),
    });
  }

  protected submit(): void {
    this.submitting.set(true);
    this.submitError.set(null);
    this.fieldErrors.set({});
    const value = this.form.getRawValue();
    const body: ProductRequest = {
      name: value.name,
      description: value.description,
      price: Number(value.price ?? 0),
      stock: Number(value.stock ?? 0),
      categoryId: Number(value.categoryId),
    };
    const id = this.id();
    const request = id ? this.api.updateProduct(id, body) : this.api.createProduct(body);
    request.subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (e: unknown) => {
        if (e instanceof ApiError && e.status === 400) {
          this.fieldErrors.set(e.errors);
        } else {
          this.submitError.set(errorMessage(e));
        }
        this.submitting.set(false);
      },
    });
  }

  protected cancel(): void {
    this.router.navigateByUrl('/');
  }
}
