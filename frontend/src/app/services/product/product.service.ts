import {Injectable} from '@angular/core';
import {HttpClient} from "@angular/common/http";
import {Observable} from "rxjs";
import {Product} from "../../model/product";
import {HttpParams} from "@angular/common/http";

@Injectable({
  providedIn: 'root'
})
export class ProductService {

  constructor(private httpClient: HttpClient) {
  }

  getProducts(): Observable<Array<Product>> {
    return this.httpClient.get<Array<Product>>('/api/product');
  }

  createProduct(product: Product): Observable<Product> {
    return this.httpClient.post<Product>('/api/product', product);
  }

  checkStock(skuCode: string, quantity: number): Observable<boolean> {
    const params = new HttpParams()
      .set('skuCode', skuCode)
      .set('quantity', quantity);
    return this.httpClient.get<boolean>('/api/inventory', {params});
  }
}
