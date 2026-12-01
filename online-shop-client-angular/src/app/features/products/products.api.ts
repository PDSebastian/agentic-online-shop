import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AppConfig } from '../../core/config/app-config';
import { Category, PageResponse, Product, ProductQuery, ProductRequest } from './products.types';

const PAGE_SIZE = 12;

@Injectable({ providedIn: 'root' })
export class ProductsApi {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfig);

  private url(path: string): string {
    return `${this.config.apiUrl}${path}`;
  }

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(this.url('/api/categories'));
  }

  getProducts(query: ProductQuery): Observable<PageResponse<Product>> {
    let params = new HttpParams()
      .set('page', query.page)
      .set('size', PAGE_SIZE)
      .set('sort', query.sort)
      .set('direction', query.direction);
    if (query.categoryId) {
      params = params.set('categoryId', query.categoryId);
    }
    if (query.search) {
      params = params.set('search', query.search);
    }
    return this.http.get<PageResponse<Product>>(this.url('/api/products'), { params });
  }

  getProduct(id: string): Observable<Product> {
    return this.http.get<Product>(this.url(`/api/products/${id}`));
  }

  createProduct(body: ProductRequest): Observable<Product> {
    return this.http.post<Product>(this.url('/api/products'), body);
  }

  updateProduct(id: string, body: ProductRequest): Observable<Product> {
    return this.http.put<Product>(this.url(`/api/products/${id}`), body);
  }

  deleteProduct(id: number): Observable<void> {
    return this.http.delete<void>(this.url(`/api/products/${id}`));
  }
}
