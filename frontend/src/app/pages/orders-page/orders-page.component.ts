import {Component, OnInit, effect, inject} from '@angular/core';
import {DatePipe, NgClass} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {Order} from '../../model/order';
import {OrderService} from '../../services/order/order.service';
import {SessionService} from '../../services/session/session.service';
import {VndPipe} from '../../shared/pipes/vnd.pipe';

@Component({
  selector: 'app-orders-page',
  standalone: true,
  imports: [DatePipe, FormsModule, NgClass, RouterLink, VndPipe],
  templateUrl: './orders-page.component.html'
})
export class OrdersPageComponent implements OnInit {
  private readonly orderService = inject(OrderService);
  readonly sessionService = inject(SessionService);

  orders: Order[] = [];
  loading = true;
  error = '';
  toast = '';

  scopeMode: 'MINE' | 'ALL' = 'MINE';
  statusFilter = 'ALL';
  searchRef = '';

  readonly statusTabs = [
    {id: 'ALL', label: 'Tất cả'},
    {id: 'PENDING', label: 'Chờ xác nhận'},
    {id: 'CONFIRMED', label: 'Đã xác nhận'},
    {id: 'SHIPPING', label: 'Đang vận chuyển'},
    {id: 'DELIVERED', label: 'Đã nhận máy'},
    {id: 'CANCELLED', label: 'Đã hủy'}
  ];

  constructor() {
    effect(() => {
      const _profile = this.sessionService.currentProfile();
      if (_profile) this.loadOrders();
    });
  }

  ngOnInit(): void {
    if (this.sessionService.isAdminMode()) this.scopeMode = 'ALL';
    this.loadOrders();
  }

  loadOrders(): void {
    this.loading = true;
    this.error = '';
    const emailParam = this.scopeMode === 'MINE' ? this.sessionService.currentProfile().email : undefined;

    this.orderService.getOrders(emailParam, this.statusFilter).subscribe({
      next: list => {
        this.orders = list;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.error = 'Không thể tải danh sách đơn hàng.';
      }
    });
  }

  get displayedOrders(): Order[] {
    const q = this.searchRef.trim().toLowerCase();
    if (!q) return this.orders;
    return this.orders.filter(o =>
      (o.orderNumber || '').toLowerCase().includes(q) ||
      (o.customerPhone || '').toLowerCase().includes(q) ||
      (o.customerEmail || '').toLowerCase().includes(q) ||
      (o.customerName || '').toLowerCase().includes(q) ||
      (o.skuCode || '').toLowerCase().includes(q)
    );
  }

  cancelOrder(order: Order): void {
    if (!order.id) return;
    this.orderService.updateOrderStatus(order.id, 'CANCELLED').subscribe({
      next: () => {
        this.toast = `Đã hủy đơn #${order.orderNumber} và hoàn lại máy về kho chi nhánh CellphoneS!`;
        setTimeout(() => (this.toast = ''), 3500);
        this.loadOrders();
      }
    });
  }

  statusLabel(status?: string): string {
    switch ((status || 'PENDING').toUpperCase()) {
      case 'PENDING': return 'Chờ xác nhận';
      case 'CONFIRMED': return 'Đã giữ máy / Xác nhận';
      case 'SHIPPING': return 'Đang giao hàng';
      case 'DELIVERED': return 'Đã giao thành công';
      case 'CANCELLED': return 'Đã hủy & hoàn kho';
      default: return status || 'Chờ xác nhận';
    }
  }

  stepIndex(status?: string): number {
    switch ((status || 'PENDING').toUpperCase()) {
      case 'PENDING': return 1;
      case 'CONFIRMED': return 2;
      case 'SHIPPING': return 3;
      case 'DELIVERED': return 4;
      default: return 0;
    }
  }
}
