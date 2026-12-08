import {Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {
  AccountProfile,
  CheckoutRequest,
  Order,
  OrderStats,
  Voucher,
  VoucherValidateResponse
} from '../../model/order';

@Injectable({
  providedIn: 'root'
})
export class OrderService {

  constructor(private httpClient: HttpClient) {}

  getOrders(email?: string, status?: string): Observable<Order[]> {
    let params = new HttpParams();
    if (email?.trim()) params = params.set('email', email.trim());
    if (status && status !== 'ALL') params = params.set('status', status);
    return this.httpClient.get<Order[]>('/api/order', {params});
  }

  getOrderByRef(ref: string): Observable<Order> {
    return this.httpClient.get<Order>(`/api/order/${encodeURIComponent(ref)}`);
  }

  orderProduct(order: Order): Observable<string> {
    return this.httpClient.post('/api/order', order, {responseType: 'text'});
  }

  checkout(request: CheckoutRequest): Observable<Order> {
    return this.httpClient.post<Order>('/api/order/checkout', request);
  }

  updateOrderStatus(id: number, status: string, paymentStatus?: string): Observable<Order> {
    return this.httpClient.put<Order>(`/api/order/${id}/status`, {status, paymentStatus});
  }

  getStats(): Observable<OrderStats> {
    return this.httpClient.get<OrderStats>('/api/order/stats');
  }

  getVouchers(activeOnly = false): Observable<Voucher[]> {
    const params = new HttpParams().set('activeOnly', activeOnly);
    return this.httpClient.get<Voucher[]>('/api/voucher', {params});
  }

  validateVoucher(code: string, subtotal: number): Observable<VoucherValidateResponse> {
    return this.httpClient.post<VoucherValidateResponse>('/api/voucher/validate', {code, subtotal});
  }

  createVoucher(voucher: Partial<Voucher>): Observable<Voucher> {
    return this.httpClient.post<Voucher>('/api/voucher', voucher);
  }

  updateVoucher(id: number, voucher: Partial<Voucher>): Observable<Voucher> {
    return this.httpClient.put<Voucher>(`/api/voucher/${id}`, voucher);
  }

  deleteVoucher(id: number): Observable<void> {
    return this.httpClient.delete<void>(`/api/voucher/${id}`);
  }

  getAccountProfiles(): Observable<AccountProfile[]> {
    return this.httpClient.get<AccountProfile[]>('/api/account/profiles');
  }

  registerAccount(payload: {
    email: string;
    firstName: string;
    lastName: string;
    phone: string;
    address: string;
    password: string;
  }): Observable<AccountProfile> {
    return this.httpClient.post<AccountProfile>('/api/account/register', payload);
  }

  loginAccount(email: string, password: string): Observable<AccountProfile> {
    return this.httpClient.post<AccountProfile>('/api/account/login', {email, password});
  }

  updateAccountProfile(id: number, payload: {
    firstName: string;
    lastName: string;
    phone: string;
    address: string;
  }): Observable<AccountProfile> {
    return this.httpClient.put<AccountProfile>(`/api/account/${id}`, payload);
  }
}
