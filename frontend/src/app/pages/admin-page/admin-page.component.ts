import {Component, OnInit, inject} from '@angular/core';
import {DatePipe, DecimalPipe, NgClass} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {Order, OrderStats, Voucher} from '../../model/order';
import {InventoryItem, Product} from '../../model/product';
import {OrderService} from '../../services/order/order.service';
import {ProductService} from '../../services/product/product.service';
import {SessionService} from '../../services/session/session.service';
import {VndPipe} from '../../shared/pipes/vnd.pipe';

@Component({
  selector: 'app-admin-page',
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, NgClass, RouterLink, VndPipe],
  templateUrl: './admin-page.component.html'
})
export class AdminPageComponent implements OnInit {
  private readonly productService = inject(ProductService);
  private readonly orderService = inject(OrderService);
  readonly sessionService = inject(SessionService);

  activeTab: 'stats' | 'products' | 'orders' | 'vouchers' = 'stats';
  toast = '';
  error = '';

  stats: OrderStats | null = null;

  products: Product[] = [];
  inventoryMap: Record<string, number> = {};
  stockDrafts: Record<string, number> = {};
  productSearch = '';
  showProductEditor = false;
  editingProductId: string | null = null;
  savingProduct = false;
  productForm: Product & {stockQuantity: number; promoText: string} = this.emptyProductForm();

  orders: Order[] = [];
  orderStatusFilter = 'ALL';
  orderSearch = '';

  vouchers: Voucher[] = [];
  voucherForm: Partial<Voucher> = {
    code: '',
    description: '',
    discountType: 'FIXED',
    discountValue: 500000,
    minOrderAmount: 10000000,
    maxDiscountAmount: 1500000,
    usageLimit: 200,
    active: true
  };

  ngOnInit(): void {
    this.sessionService.setMode('ADMIN');
    this.refreshAll();
  }

  refreshAll(): void {
    this.loadStats();
    this.loadProductsAndInventory();
    this.loadOrders();
    this.loadVouchers();
  }

  loadStats(): void {
    this.orderService.getStats().subscribe({
      next: data => (this.stats = data),
      error: () => {}
    });
  }

  loadProductsAndInventory(): void {
    this.productService.getProducts().subscribe({
      next: list => (this.products = list),
      error: () => {}
    });

    this.productService.getAllInventory().subscribe({
      next: invList => {
        const map: Record<string, number> = {};
        for (const item of invList) {
          map[item.skuCode] = item.quantity;
          this.stockDrafts[item.skuCode] = item.quantity;
        }
        this.inventoryMap = map;
      },
      error: () => {}
    });
  }

  loadOrders(): void {
    this.orderService.getOrders(undefined, this.orderStatusFilter).subscribe({
      next: list => (this.orders = list),
      error: () => {}
    });
  }

  loadVouchers(): void {
    this.orderService.getVouchers(false).subscribe({
      next: list => (this.vouchers = list),
      error: () => {}
    });
  }

  syncCellphonesCatalog(): void {
    this.productService.seedCatalog().subscribe({
      next: () => {
        this.loadProductsAndInventory();
        this.notify('Đã đồng bộ toàn bộ 10 dòng máy VN/A & nâng cấp bảng giá VNĐ chuẩn CellphoneS!');
      }
    });
  }

  get totalStockUnits(): number {
    return Object.values(this.inventoryMap).reduce((sum, q) => sum + (q || 0), 0);
  }

  get lowOrOutStockCount(): number {
    return this.products.filter(p => (this.inventoryMap[p.skuCode] ?? 0) <= 5).length;
  }

  get filteredProducts(): Product[] {
    const q = this.productSearch.trim().toLowerCase();
    if (!q) return this.products;
    return this.products.filter(p =>
      p.name.toLowerCase().includes(q) ||
      p.skuCode.toLowerCase().includes(q) ||
      (p.brand || '').toLowerCase().includes(q)
    );
  }

  get filteredOrders(): Order[] {
    const q = this.orderSearch.trim().toLowerCase();
    if (!q) return this.orders;
    return this.orders.filter(o =>
      (o.orderNumber || '').toLowerCase().includes(q) ||
      (o.customerName || '').toLowerCase().includes(q) ||
      (o.customerEmail || '').toLowerCase().includes(q) ||
      (o.customerPhone || '').toLowerCase().includes(q)
    );
  }

  openNewProductForm(): void {
    this.editingProductId = null;
    this.productForm = this.emptyProductForm();
    this.showProductEditor = true;
  }

  openEditProductForm(product: Product): void {
    this.editingProductId = product.id || null;
    this.productForm = {
      ...this.emptyProductForm(),
      ...product,
      stockQuantity: this.inventoryMap[product.skuCode] ?? 25,
      promoText: (product.promotions || []).join('\n')
    };
    this.showProductEditor = true;
  }

  saveProduct(): void {
    if (!this.productForm.name.trim() || !this.productForm.skuCode.trim()) {
      this.error = 'Vui lòng nhập Tên điện thoại và Mã SKU.';
      return;
    }
    this.savingProduct = true;
    this.error = '';

    const promos = this.productForm.promoText
      .split('\n')
      .map(line => line.trim())
      .filter(Boolean);

    const payload: Product = {
      name: this.productForm.name.trim(),
      skuCode: this.productForm.skuCode.trim(),
      brand: this.productForm.brand,
      price: Number(this.productForm.price) || 0,
      originalPrice: this.productForm.originalPrice ? Number(this.productForm.originalPrice) : undefined,
      ram: this.productForm.ram,
      storage: this.productForm.storage,
      color: this.productForm.color,
      screenSize: this.productForm.screenSize,
      chipset: this.productForm.chipset,
      camera: this.productForm.camera,
      battery: this.productForm.battery,
      os: this.productForm.os,
      imageUrl: this.productForm.imageUrl,
      featured: Boolean(this.productForm.featured),
      flashSale: Boolean(this.productForm.flashSale),
      installmentZeroPercent: Boolean(this.productForm.installmentZeroPercent),
      tradeInSubsidy: Number(this.productForm.tradeInSubsidy) || 1500000,
      smemberDiscount: Number(this.productForm.smemberDiscount) || 150000,
      warrantyMonths: Number(this.productForm.warrantyMonths) || 12,
      promotions: promos,
      description: this.productForm.description
    };

    const req$ = this.editingProductId
      ? this.productService.updateProduct(this.editingProductId, payload)
      : this.productService.createProduct(payload);

    req$.subscribe({
      next: saved => {
        const stockQty = Math.max(0, Number(this.productForm.stockQuantity) || 0);
        this.productService.updateStock(saved.skuCode, stockQty).subscribe({
          next: () => {
            this.savingProduct = false;
            this.showProductEditor = false;
            this.loadProductsAndInventory();
            this.notify(`Đã lưu ${saved.name} và cập nhật kho (${stockQty} máy)!`);
          },
          error: () => {
            this.savingProduct = false;
            this.showProductEditor = false;
            this.loadProductsAndInventory();
            this.notify(`Đã lưu ${saved.name}!`);
          }
        });
      },
      error: err => {
        this.savingProduct = false;
        this.error = err?.error?.message || 'Không thể lưu sản phẩm.';
      }
    });
  }

  deleteProduct(product: Product): void {
    if (!product.id) return;
    this.productService.deleteProduct(product.id).subscribe({
      next: () => {
        this.loadProductsAndInventory();
        this.notify(`Đã xóa sản phẩm ${product.name}.`);
      }
    });
  }

  saveInlineStock(skuCode: string): void {
    const qty = Math.max(0, Number(this.stockDrafts[skuCode] ?? 0));
    this.productService.updateStock(skuCode, qty).subscribe({
      next: (inv: InventoryItem) => {
        this.inventoryMap[skuCode] = inv.quantity;
        this.stockDrafts[skuCode] = inv.quantity;
        this.notify(`Đã cập nhật tồn kho chi nhánh cho ${skuCode}: ${inv.quantity} máy.`);
      }
    });
  }

  changeOrderStatus(order: Order, nextStatus: string, paymentStatus?: string): void {
    if (!order.id) return;
    this.orderService.updateOrderStatus(order.id, nextStatus, paymentStatus).subscribe({
      next: () => {
        this.loadOrders();
        this.loadStats();
        this.loadProductsAndInventory();
        this.notify(`Đơn #${order.orderNumber} → ${nextStatus}!`);
      }
    });
  }

  createVoucher(): void {
    if (!this.voucherForm.code?.trim() || !this.voucherForm.description?.trim()) {
      this.error = 'Vui lòng nhập Mã voucher và Nội dung ưu đãi.';
      return;
    }
    this.orderService.createVoucher(this.voucherForm).subscribe({
      next: created => {
        this.loadVouchers();
        this.voucherForm = {
          code: '',
          description: '',
          discountType: 'FIXED',
          discountValue: 500000,
          minOrderAmount: 10000000,
          maxDiscountAmount: 1500000,
          usageLimit: 200,
          active: true
        };
        this.notify(`Đã phát hành mã ưu đãi ${created.code}!`);
      },
      error: err => {
        this.error = err?.error?.message || 'Không thể tạo mã giảm giá.';
      }
    });
  }

  toggleVoucher(voucher: Voucher): void {
    if (!voucher.id) return;
    this.orderService.updateVoucher(voucher.id, {...voucher, active: !voucher.active}).subscribe({
      next: () => {
        this.loadVouchers();
        this.notify(`Đã cập nhật trạng thái mã ${voucher.code}.`);
      }
    });
  }

  removeVoucher(voucher: Voucher): void {
    if (!voucher.id) return;
    this.orderService.deleteVoucher(voucher.id).subscribe({
      next: () => {
        this.loadVouchers();
        this.notify(`Đã xóa mã ${voucher.code}.`);
      }
    });
  }

  statusPercent(count: number): number {
    const total = this.stats?.totalOrders || 0;
    return total === 0 ? 0 : Math.round((count / total) * 100);
  }

  topProductPercent(revenue: number): number {
    const max = this.stats?.topProducts?.[0]?.revenue || 0;
    return max <= 0 ? 0 : Math.max(8, Math.round((revenue / max) * 100));
  }

  private emptyProductForm(): Product & {stockQuantity: number; promoText: string} {
    return {
      skuCode: '',
      name: '',
      brand: 'Apple',
      price: 28990000,
      originalPrice: 31990000,
      ram: '8GB',
      storage: '256GB',
      color: 'Titan Tự Nhiên',
      screenSize: '6.9" Super Retina XDR OLED 120Hz',
      chipset: 'Apple A18 Pro',
      camera: '48MP + 48MP + 12MP Tele 5x',
      battery: '4685 mAh · Sạc nhanh USB-C',
      os: 'iOS 18',
      imageUrl: '',
      featured: true,
      flashSale: false,
      installmentZeroPercent: true,
      tradeInSubsidy: 2500000,
      smemberDiscount: 290000,
      warrantyMonths: 12,
      description: '',
      stockQuantity: 30,
      promoText: 'Thu cũ lên đời trợ giá 2.500.000₫\nTrả góp 0% lãi suất qua thẻ tín dụng\nGiảm thêm 300.000₫ cho S-Student'
    };
  }

  private notify(msg: string): void {
    this.error = '';
    this.toast = msg;
    setTimeout(() => {
      if (this.toast === msg) this.toast = '';
    }, 3400);
  }
}
