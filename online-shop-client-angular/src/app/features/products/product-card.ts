import { Component, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { formatPrice } from '../../shared/format';
import { BadgeDirective } from '../../shared/ui/badge';
import { ButtonDirective } from '../../shared/ui/button';
import {
  CardContentDirective,
  CardDirective,
  CardFooterDirective,
  CardHeaderDirective,
  CardTitleDirective,
} from '../../shared/ui/card';
import { Product } from './products.types';

@Component({
  selector: 'app-product-card',
  imports: [
    RouterLink,
    BadgeDirective,
    ButtonDirective,
    CardDirective,
    CardHeaderDirective,
    CardTitleDirective,
    CardContentDirective,
    CardFooterDirective,
  ],
  template: `
    <article appCard class="flex h-full flex-col" [attr.aria-label]="product().name">
      <div appCardHeader>
        <span appBadge class="w-fit">{{ product().category.name }}</span>
        <h3 appCardTitle>{{ product().name }}</h3>
      </div>
      <div appCardContent class="flex-1">
        <p class="text-sm text-muted-foreground">{{ product().description }}</p>
        <p class="mt-3 text-lg font-semibold">{{ price() }}</p>
        <p class="text-sm text-muted-foreground">
          @if (product().stock > 0) {
            În stoc: {{ product().stock }}
          } @else {
            Stoc epuizat
          }
        </p>
      </div>
      <div appCardFooter class="flex-wrap">
        <button
          appButton
          size="sm"
          type="button"
          [disabled]="product().stock === 0"
          (click)="addToCart.emit(product())"
        >
          Adaugă în coș
        </button>
        @if (isAdmin()) {
          <a appButton variant="outline" size="sm" [routerLink]="['/admin/products', product().id, 'edit']">
            Editează
          </a>
          <button appButton variant="destructive" size="sm" type="button" (click)="remove.emit(product())">
            Șterge
          </button>
        }
      </div>
    </article>
  `,
})
export class ProductCardComponent {
  readonly product = input.required<Product>();
  readonly isAdmin = input(false);

  readonly addToCart = output<Product>();
  readonly remove = output<Product>();

  protected price(): string {
    return formatPrice(this.product().price);
  }
}
