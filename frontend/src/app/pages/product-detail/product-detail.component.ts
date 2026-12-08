import {Component, OnInit, inject} from '@angular/core';
import {DatePipe, DecimalPipe, NgClass} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {InventoryItem, Product, Review} from '../../model/product';
import {CartService} from '../../services/cart/cart.service';
import {CompareWishlistService} from '../../services/compare/compare-wishlist.service';
import {ProductService} from '../../services/product/product.service';
import {SessionService} from '../../services/session/session.service';
import {VndPipe} from '../../shared/pipes/vnd.pipe';

@Component({
  selector: 'app-product-detail',
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, NgClass, RouterLink, VndPipe],
  templateUrl: './product-detail.component.html'
})
export class ProductDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly productService = inject(ProductService);
  readonly cartService = inject(CartService);
  readonly sessionService = inject(SessionService);
  readonly cpsState = inject(CompareWishlistService);

  product: Product | null = null;
  relatedVariants: Product[] = [];
  inventory: InventoryItem | null = null;
  reviews: Review[] = [];
  loading = true;
  error = '';
  toast = '';

  // Chế độ giá: Mua thẳng vs Thu cũ lên đời
  pricingTab: 'DIRECT' | 'TRADE_IN' = 'DIRECT';
  showInstallmentPanel = false;

  // Thu cũ đổi mới
  readonly oldDevices = [
    {name: 'iPhone 14 Pro Max 256GB', baseValue: 18500000},
    {name: 'iPhone 14 Pro 128GB', baseValue: 15200000},
    {name: 'iPhone 13 128GB', baseValue: 9800000},
    {name: 'Samsung Galaxy S23 Ultra 256GB', baseValue: 15500000},
    {name: 'Samsung Galaxy Z Flip5 256GB', baseValue: 10500000},
    {name: 'Xiaomi 13 5G 256GB', baseValue: 8200000}
  ];
  readonly deviceConditions = [
    {label: 'Loại 1: Máy đẹp 99%, Pin ≥ 85%, đầy đủ chức năng', factor: 1.0},
    {label: 'Loại 2: Trầy xước nhẹ vỏ/màn, chức năng bình thường', factor: 0.88},
    {label: 'Loại 3: Cấn móp nhẹ, pin dưới 85%, màn không ám ố', factor: 0.76}
  ];
  selectedOldDeviceIndex = 0;
  selectedConditionIndex = 0;

  // Gói bảo hành mở rộng CellphoneS
  readonly warrantyPackages = [
    {id: 'STD', name: 'Bảo hành chính hãng tiêu chuẩn', desc: 'Theo chính sách NSX tại TTBH ủy quyền', fee: 0},
    {id: 'VIP_1TO1', name: 'Bảo hành 1 đổi 1 VIP 12 tháng', desc: 'Lỗi phần cứng NSX đổi máy tương đương ngay lập tức', fee: 990000},
    {id: 'S24_DROP', name: 'Bảo hành Rơi vỡ - Ngấm nước S24+ (12 tháng)', desc: 'Hỗ trợ đến 85% chi phí sửa chữa/thay thế linh kiện tai nạn', fee: 1490000}
  ];
  selectedWarrantyId = 'STD';

  // Bảng tính Trả góp 0%
  downPaymentPercent = 30;
  selectedInstallmentMonths = 6;

  // Review form
  starFilter = 0;
  ratingInput = 5;
  commentInput = '';
  submittingReview = false;
  reviewError = '';

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (id) this.loadProduct(id);
    });
  }

  loadProduct(id: string): void {
    this.loading = true;
    this.error = '';
    this.productService.getProductById(id).subscribe({
      next: prod => {
        this.product = this.normalizeVnd(prod);
        this.loading = false;

        if (prod.skuCode) {
          this.productService.getStockBySku(prod.skuCode).subscribe({
            next: inv => (this.inventory = inv),
            error: () => {}
          });
        }
        if (prod.brand) {
          this.productService.getProducts({brand: prod.brand}).subscribe({
            next: list => (this.relatedVariants = list.map(p => this.normalizeVnd(p)).slice(0, 3)),
            error: () => {}
          });
        }
        if (prod.id) {
          this.loadReviews(prod.id);
        }
      },
      error: () => {
        this.loading = false;
        this.error = 'Không tìm thấy sản phẩm yêu cầu.';
      }
    });
  }

  loadReviews(productId: string): void {
    this.productService.getReviews(productId).subscribe({
      next: list => (this.reviews = list),
      error: () => {}
    });
  }

  get selectedWarranty() {
    return this.warrantyPackages.find(w => w.id === this.selectedWarrantyId) || this.warrantyPackages[0];
  }

  get oldDeviceTradePrice(): number {
    const dev = this.oldDevices[this.selectedOldDeviceIndex] || this.oldDevices[0];
    const cond = this.deviceConditions[this.selectedConditionIndex] || this.deviceConditions[0];
    return Math.round((dev.baseValue * cond.factor) / 10000) * 10000;
  }

  get tradeInSubsidyAmount(): number {
    return this.product?.tradeInSubsidy || 2000000;
  }

  get totalTradeInSupport(): number {
    return this.oldDeviceTradePrice + this.tradeInSubsidyAmount;
  }

  get tradeInPayDifference(): number {
    if (!this.product) return 0;
    return Math.max(0, this.product.price - this.totalTradeInSupport);
  }

  monthlyInstallment(months: number): number {
    if (!this.product) return 0;
    const total = this.product.price + this.selectedWarranty.fee;
    const financed = total * (1 - this.downPaymentPercent / 100);
    return Math.round(financed / months);
  }

  downPaymentAmount(): number {
    if (!this.product) return 0;
    const total = this.product.price + this.selectedWarranty.fee;
    return Math.round((total * this.downPaymentPercent) / 100);
  }

  get filteredReviews(): Review[] {
    if (this.starFilter === 0) return this.reviews;
    return this.reviews.filter(r => r.rating === this.starFilter);
  }

  addToCart(): void {
    if (!this.product) return;
    if (this.inventory && this.inventory.quantity <= 0) return;
    this.syncWarrantyOptionToCart();
    this.cartService.addToCart(this.product, 1, this.inventory?.quantity);
    this.notify(`🛍️ Đã thêm ${this.product.name} vào giỏ hàng!`);
  }

  buyNowStandard(): void {
    if (!this.product) return;
    if (this.inventory && this.inventory.quantity <= 0) return;
    this.syncWarrantyOptionToCart();
    this.cartService.updateCheckoutOptions({
      paymentPlan: 'FULL',
      installmentMonths: 0,
      tradeInDevice: '',
      tradeInEstimate: 0
    });
    this.cartService.addToCart(this.product, 1, this.inventory?.quantity);
    this.router.navigateByUrl('/checkout');
  }

  buyWithTradeIn(): void {
    if (!this.product) return;
    if (this.inventory && this.inventory.quantity <= 0) return;
    const dev = this.oldDevices[this.selectedOldDeviceIndex];
    const cond = this.deviceConditions[this.selectedConditionIndex];
    this.syncWarrantyOptionToCart();
    this.cartService.updateCheckoutOptions({
      tradeInDevice: `${dev.name} (${cond.label.split(':')[0]})`,
      tradeInEstimate: this.totalTradeInSupport
    });
    this.cartService.addToCart(this.product, 1, this.inventory?.quantity);
    this.router.navigateByUrl('/checkout');
  }

  buyWithInstallment(months?: number): void {
    if (!this.product) return;
    if (this.inventory && this.inventory.quantity <= 0) return;
    const targetMonths = months || this.selectedInstallmentMonths || 6;
    this.syncWarrantyOptionToCart();
    this.cartService.updateCheckoutOptions({
      paymentPlan: 'INSTALLMENT_0',
      installmentMonths: targetMonths
    });
    this.cartService.addToCart(this.product, 1, this.inventory?.quantity);
    this.router.navigateByUrl('/checkout');
  }

  submitReview(): void {
    if (!this.product?.id) return;
    if (!this.commentInput.trim()) {
      this.reviewError = 'Vui lòng chia sẻ nhận xét thực tế của bạn về máy.';
      return;
    }
    this.submittingReview = true;
    this.reviewError = '';
    const p = this.sessionService.currentProfile();

    this.productService.addReview(this.product.id, {
      customerName: `${p.lastName} ${p.firstName}`.trim(),
      customerEmail: p.email,
      rating: this.ratingInput,
      comment: this.commentInput.trim()
    }).subscribe({
      next: () => {
        this.submittingReview = false;
        this.commentInput = '';
        this.ratingInput = 5;
        this.loadProduct(this.product!.id!);
        this.notify('Cảm ơn đánh giá của bạn trên hệ thống CellphoneS!');
      },
      error: () => {
        this.submittingReview = false;
        this.reviewError = 'Không thể gửi đánh giá lúc này.';
      }
    });
  }

  deleteReview(reviewId: string): void {
    if (!this.product?.id) return;
    this.productService.deleteReview(this.product.id, reviewId).subscribe({
      next: () => this.loadProduct(this.product!.id!)
    });
  }

  brandGraphicClass(brand?: string): string {
    const b = (brand || '').toLowerCase();
    if (b.includes('apple')) return 'brand-apple';
    if (b.includes('samsung')) return 'brand-samsung';
    if (b.includes('xiaomi')) return 'brand-xiaomi';
    if (b.includes('oppo')) return 'brand-oppo';
    return 'brand-google';
  }

  starsArray(count: number): number[] {
    return Array.from({length: Math.max(0, Math.round(count))}, (_, i) => i);
  }

  private syncWarrantyOptionToCart(): void {
    const w = this.selectedWarranty;
    this.cartService.updateCheckoutOptions({
      warrantyPackage: w.name,
      warrantyFee: w.fee
    });
  }

  private normalizeVnd(p: Product): Product {
    if (p.price > 0 && p.price < 50000) {
      return {
        ...p,
        price: p.price * 25000,
        originalPrice: p.originalPrice && p.originalPrice < 50000 ? p.originalPrice * 25000 : p.price * 25000 * 1.1
      };
    }
    return p;
  }

  private notify(msg: string): void {
    this.toast = msg;
    setTimeout(() => {
      if (this.toast === msg) this.toast = '';
    }, 3200);
  }
}
