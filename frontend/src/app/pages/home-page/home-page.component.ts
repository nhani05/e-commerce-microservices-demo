import {Component, OnInit, inject} from '@angular/core';
import {CurrencyPipe, NgClass} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {forkJoin} from 'rxjs';
import {Order, UserDetails} from '../../model/order';
import {Product} from '../../model/product';
import {OrderService} from '../../services/order/order.service';
import {ProductService} from '../../services/product/product.service';

type StockState = 'idle' | 'checking' | 'available' | 'unavailable' | 'error';

@Component({
  selector: 'app-homepage',
  templateUrl: './home-page.component.html',
  standalone: true,
  imports: [CurrencyPipe, FormsModule, NgClass, RouterLink],
  styleUrl: './home-page.component.css'
})
export class HomePageComponent implements OnInit {
  private readonly productService = inject(ProductService);
  private readonly orderService = inject(OrderService);

  products: Product[] = [];
  orders: Order[] = [];
  activeView: 'catalog' | 'orders' = 'catalog';
  loadingProducts = true;
  loadingOrders = false;
  creatingDemoCatalog = false;
  submittingSku = '';
  productError = '';
  orderError = '';
  notice = '';
  buyer: UserDetails = {
    firstName: 'Demo',
    lastName: 'Learner',
    email: 'learner@example.com'
  };
  quantities: Record<string, number> = {};
  stockStates: Record<string, StockState> = {};
  stockMessages: Record<string, string> = {};

  readonly demoProducts: Product[] = [
    {skuCode: 'iphone_15_pro_256_black', name: 'iPhone 15 Pro', brand: 'Apple', storage: '256GB', ram: '8GB', color: 'Đen', description: 'Chip A17 Pro, khung titan, camera 48MP.', price: 999},
    {skuCode: 'galaxy_s24_ultra_512_gray', name: 'Galaxy S24 Ultra', brand: 'Samsung', storage: '512GB', ram: '12GB', color: 'Xám', description: 'Bút S Pen, camera zoom 100x, màn hình 6.8 inch.', price: 1199},
    {skuCode: 'xiaomi_14_256_white', name: 'Xiaomi 14', brand: 'Xiaomi', storage: '256GB', ram: '12GB', color: 'Trắng', description: 'Ống kính Leica, sạc nhanh 90W, hiệu năng mạnh.', price: 749},
    {skuCode: 'oppo_find_x7_256_blue', name: 'OPPO Find X7', brand: 'OPPO', storage: '256GB', ram: '12GB', color: 'Xanh', description: 'Camera tele kép, pin 5000mAh, sạc nhanh 100W.', price: 799}
  ];


  ngOnInit(): void {
    this.loadProducts();
    this.loadOrders();
  }

  loadProducts(): void {
    this.loadingProducts = true;
    this.productError = '';
    this.productService.getProducts().subscribe({
      next: products => {
        this.products = products;
        for (const product of products) {
          this.quantities[product.skuCode] ??= 1;
          this.stockStates[product.skuCode] ??= 'idle';
        }
        this.loadingProducts = false;
      },
      error: () => {
        this.productError = 'Không thể kết nối Product Service. Hãy kiểm tra stack MVP.';
        this.loadingProducts = false;
      }
    });
  }

  loadOrders(): void {
    this.loadingOrders = true;
    this.orderError = '';
    this.orderService.getOrders().subscribe({
      next: orders => {
        this.orders = [...orders].reverse();
        this.loadingOrders = false;
      },
      error: () => {
        this.orderError = 'Không thể tải lịch sử đơn hàng.';
        this.loadingOrders = false;
      }
    });
  }

  seedDemoCatalog(): void {
    this.creatingDemoCatalog = true;
    this.notice = '';
    forkJoin(this.demoProducts.map(product => this.productService.createProduct(product))).subscribe({
      next: products => {
        this.products = products;
        this.products.forEach(product => {
          this.quantities[product.skuCode] = 1;
          this.stockStates[product.skuCode] = 'idle';
        });
        this.creatingDemoCatalog = false;
        this.notice = 'Đã tạo 4 sản phẩm mẫu trong Product Service.';
      },
      error: () => {
        this.creatingDemoCatalog = false;
        this.productError = 'Chưa tạo được danh mục mẫu. Hãy thử lại sau.';
      }
    });
  }

  quantityFor(product: Product): number {
    return Number(this.quantities[product.skuCode] ?? 1);
  }

  checkStock(product: Product): void {
    const quantity = this.quantityFor(product);
    if (!Number.isInteger(quantity) || quantity < 1) {
      this.stockStates[product.skuCode] = 'unavailable';
      this.stockMessages[product.skuCode] = 'Số lượng phải từ 1 trở lên.';
      return;
    }

    this.stockStates[product.skuCode] = 'checking';
    this.stockMessages[product.skuCode] = '';
    this.productService.checkStock(product.skuCode, quantity).subscribe({
      next: available => {
        this.stockStates[product.skuCode] = available ? 'available' : 'unavailable';
        this.stockMessages[product.skuCode] = available
          ? `Inventory Service: đủ hàng cho ${quantity} sản phẩm.`
          : 'Inventory Service: không đủ tồn kho cho SKU này.';
      },
      error: () => {
        this.stockStates[product.skuCode] = 'error';
        this.stockMessages[product.skuCode] = 'Không thể kết nối Inventory Service.';
      }
    });
  }

  placeOrder(product: Product): void {
    const quantity = this.quantityFor(product);
    if (!this.buyer.firstName.trim() || !this.buyer.lastName.trim() || !this.buyer.email.trim()) {
      this.notice = 'Nhập tên và email người mua trước khi đặt hàng.';
      return;
    }
    if (!Number.isInteger(quantity) || quantity < 1) {
      this.stockStates[product.skuCode] = 'unavailable';
      this.stockMessages[product.skuCode] = 'Số lượng phải từ 1 trở lên.';
      return;
    }

    this.submittingSku = product.skuCode;
    this.notice = '';
    this.productService.checkStock(product.skuCode, quantity).subscribe({
      next: available => {
        if (!available) {
          this.stockStates[product.skuCode] = 'unavailable';
          this.stockMessages[product.skuCode] = 'Không đủ tồn kho cho số lượng này.';
          this.submittingSku = '';
          return;
        }

        const order: Order = {
          skuCode: product.skuCode,
          price: product.price,
          quantity,
          userDetails: {
            firstName: this.buyer.firstName.trim(),
            lastName: this.buyer.lastName.trim(),
            email: this.buyer.email.trim()
          }
        };
        this.orderService.orderProduct(order).subscribe({
          next: () => {
            this.stockStates[product.skuCode] = 'available';
            this.stockMessages[product.skuCode] = 'Tồn kho đã được xác nhận.';
            this.notice = `Đã đặt ${quantity} ${product.name}. Notification Service sẽ gửi email demo.`;
            this.submittingSku = '';
            this.loadOrders();
          },
          error: () => {
            this.notice = 'Đặt hàng thất bại. Hãy xem log Order Service để tìm hiểu thêm.';
            this.submittingSku = '';
          }
        });
      },
      error: () => {
        this.stockStates[product.skuCode] = 'error';
        this.stockMessages[product.skuCode] = 'Không thể kết nối Inventory Service.';
        this.notice = 'Không kiểm tra được tồn kho, đơn hàng chưa được gửi.';
        this.submittingSku = '';
      }
    });
  }

  chooseView(view: 'catalog' | 'orders'): void {
    this.activeView = view;
    if (view === 'orders') {
      this.loadOrders();
    }
  }
}
