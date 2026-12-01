import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AppConfig } from '../../core/config/app-config';
import { Order } from './orders.types';

@Injectable({ providedIn: 'root' })
export class OrdersApi {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfig);

  placeOrder(): Observable<Order> {
    return this.http.post<Order>(`${this.config.apiUrl}/api/orders`, null);
  }

  getOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.config.apiUrl}/api/orders`);
  }
}
