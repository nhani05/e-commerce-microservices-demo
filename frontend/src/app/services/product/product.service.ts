import {Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {InventoryItem, Product, ProductFilter, Review, ReviewRequest} from '../../model/product';

@Injectable({
  providedIn: 'root'
})
export class ProductService {

  constructor(private httpClient: HttpClient) {}

  getProducts(filter?: ProductFilter): Observable<Product[]> {
    let params = new HttpParams();
    if (filter) {
      if (filter.keyword?.trim()) params = params.set('keyword', filter.keyword.trim());
      if (filter.brand && filter.brand !== 'ALL') params = params.set('brand', filter.brand);
      if (filter.ram && filter.ram !== 'ALL') params = params.set('ram', filter.ram);
      if (filter.storage && filter.storage !== 'ALL') params = params.set('storage', filter.storage);
      if (filter.minPrice != null) params = params.set('minPrice', filter.minPrice);
      if (filter.maxPrice != null) params = params.set('maxPrice', filter.maxPrice);
      if (filter.featured != null) params = params.set('featured', filter.featured);
      if (filter.sortBy) params = params.set('sortBy', filter.sortBy);
    }
    return this.httpClient.get<Product[]>('/api/product', {params});
  }

  getProductById(id: string): Observable<Product> {
    return this.httpClient.get<Product>(`/api/product/${encodeURIComponent(id)}`);
  }

  createProduct(product: Product): Observable<Product> {
    return this.httpClient.post<Product>('/api/product', product);
  }

  updateProduct(id: string, product: Product): Observable<Product> {
    return this.httpClient.put<Product>(`/api/product/${encodeURIComponent(id)}`, product);
  }

  deleteProduct(id: string): Observable<void> {
    return this.httpClient.delete<void>(`/api/product/${encodeURIComponent(id)}`);
  }

  seedCatalog(): Observable<Product[]> {
    return this.httpClient.post<Product[]>('/api/product/seed', {});
  }

  getReviews(productId: string): Observable<Review[]> {
    return this.httpClient.get<Review[]>(`/api/product/${encodeURIComponent(productId)}/reviews`);
  }

  addReview(productId: string, review: ReviewRequest): Observable<Review> {
    return this.httpClient.post<Review>(`/api/product/${encodeURIComponent(productId)}/reviews`, review);
  }

  deleteReview(productId: string, reviewId: string): Observable<void> {
    return this.httpClient.delete<void>(`/api/product/${encodeURIComponent(productId)}/reviews/${encodeURIComponent(reviewId)}`);
  }

  checkStock(skuCode: string, quantity: number): Observable<boolean> {
    const params = new HttpParams()
      .set('skuCode', skuCode)
      .set('quantity', quantity);
    return this.httpClient.get<boolean>('/api/inventory', {params});
  }

  getAllInventory(): Observable<InventoryItem[]> {
    return this.httpClient.get<InventoryItem[]>('/api/inventory/all');
  }

  getStockBySku(skuCode: string): Observable<InventoryItem> {
    return this.httpClient.get<InventoryItem>(`/api/inventory/sku/${encodeURIComponent(skuCode)}`);
  }

  getBatchInventory(skuCodes: string[]): Observable<InventoryItem[]> {
    if (!skuCodes.length) {
      return this.getAllInventory();
    }
    const params = new HttpParams().set('skuCodes', skuCodes.join(','));
    return this.httpClient.get<InventoryItem[]>('/api/inventory/batch', {params});
  }

  updateStock(skuCode: string, quantity: number): Observable<InventoryItem> {
    return this.httpClient.put<InventoryItem>(`/api/inventory/${encodeURIComponent(skuCode)}`, {quantity});
  }
}
