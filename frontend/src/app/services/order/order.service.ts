import { Injectable } from '@angular/core';
import {Observable} from "rxjs";
import {HttpClient} from "@angular/common/http";
import {Order} from "../../model/order";

@Injectable({
  providedIn: 'root'
})
export class OrderService {

  constructor(private httpClient: HttpClient) {
  }

  getOrders(): Observable<Array<Order>> {
    return this.httpClient.get<Array<Order>>('/api/order');
  }

  orderProduct(order: Order): Observable<string> {
    return this.httpClient.post('/api/order', order, {responseType: 'text'});
  }
}
