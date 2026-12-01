import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AppConfig } from '../../core/config/app-config';
import { Cart } from './cart.types';

@Injectable({ providedIn: 'root' })
export class CartApi {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfig);

  private url(path: string): string {
    return `${this.config.apiUrl}${path}`;
  }

  getCart(): Observable<Cart> {
    return this.http.get<Cart>(this.url('/api/cart'));
  }

  addToCart(productId: number, quantity: number): Observable<Cart> {
    return this.http.post<Cart>(this.url('/api/cart/items'), { productId, quantity });
  }

  updateItem(productId: number, quantity: number): Observable<Cart> {
    return this.http.put<Cart>(this.url(`/api/cart/items/${productId}`), { quantity });
  }

  removeItem(productId: number): Observable<void> {
    return this.http.delete<void>(this.url(`/api/cart/items/${productId}`));
  }
}
