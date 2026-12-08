import {Component, OnDestroy, OnInit, effect, inject} from '@angular/core';
import {DecimalPipe, NgClass} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {Router, RouterLink} from '@angular/router';
import {Voucher} from '../../model/order';
import {InventoryItem, Product} from '../../model/product';
import {CartService} from '../../services/cart/cart.service';
import {CompareWishlistService} from '../../services/compare/compare-wishlist.service';
import {OrderService} from '../../services/order/order.service';
import {ProductService} from '../../services/product/product.service';
import {SessionService} from '../../services/session/session.service';
import {VndPipe} from '../../shared/pipes/vnd.pipe';

@Component({
  selector: 'app-homepage',
  templateUrl: './home-page.component.html',
  standalone: true,
  imports: [DecimalPipe, FormsModule, NgClass, RouterLink, VndPipe],
  styleUrl: './home-page.component.css'
})
export class HomePageComponent implements OnInit, OnDestroy {
  private readonly productService = inject(ProductService);
  private readonly orderService = inject(OrderService);
  readonly cartService = inject(CartService);
  readonly sessionService = inject(SessionService);
  readonly cpsState = inject(CompareWishlistService);
  private readonly router = inject(Router);

  allProducts: Product[] = [];
  filteredProducts: Product[] = [];
  hotSaleProducts: Product[] = [];
  inventoryMap: Record<string, InventoryItem> = {};
  vouchers: Voucher[] = [];

  loadingProducts = true;
  seedingCatalog = false;
  productError = '';
  toastMessage = '';

  // Hero Slider & Countdown
  activeSlide = 0;
  countdownHours = '04';
  countdownMinutes = '38';
  countdownSeconds = '59';
  private timerId: ReturnType<typeof setInterval> | null = null;
  private sliderId: ReturnType<typeof setInterval> | null = null;
  private remainingSeconds = 4 * 3600 + 38 * 60 + 59;

  readonly bannerSlides = [
    {
      pill: 'MỞ BÁN CHÍNH HÃNG VN/A',
      title: 'iPhone 16 Pro Max Titan Sa Mạc',
      subtitle: 'Thu cũ lên đời trợ giá 3.000.000₫ · Trả góp 0% trả trước từ 0₫ · Sẵn hàng giao ngay 2H',
      priceText: 'Giá ưu đãi từ 33.490.000₫',
      tabTitle: 'IPHONE 16 PRO MAX',
      tabSub: 'Trợ giá đến 3 triệu',
      skuTarget: 'iphone_16_promax_256_titan'
    },
    {
      pill: 'QUYỀN NĂNG GALAXY AI',
      title: 'Samsung Galaxy S24 Ultra 512GB',
      subtitle: 'Tặng ốp lưng chính hãng · Phiên dịch AI tiếng Việt · Kính Gorilla Armor chống lóa đỉnh cao',
      priceText: 'Chỉ còn 29.990.000₫',
      tabTitle: 'GALAXY S24 ULTRA',
      tabSub: 'Giảm ngay 3.5 triệu',
      skuTarget: 'galaxy_s24_ultra_512_gray'
    },
    {
      pill: 'TUYỆT TÁC QUANG HỌC LEICA',
      title: 'Xiaomi 14 5G Chính Hãng',
      subtitle: 'Đặc quyền Bảo hành 24 tháng + 6 tháng rơi vỡ màn hình · Tặng sẵn sạc nhanh 90W',
      priceText: 'Giá sốc 19.490.000₫',
      tabTitle: 'XIAOMI 14 LEICA',
      tabSub: 'Bảo hành 24 tháng',
      skuTarget: 'xiaomi_14_256_white'
    },
    {
      pill: 'BIỂU TƯỢNG GẬP MỞ AI',
      title: 'Samsung Galaxy Z Flip6 5G',
      subtitle: 'Tặng gói Samsung Care+ 1 năm toàn diện · Giảm thêm Smember tới 240.000₫',
      priceText: 'Ưu đãi 23.990.000₫',
      tabTitle: 'GALAXY Z FLIP6',
      tabSub: 'Tặng Care+ 1 năm',
      skuTarget: 'galaxy_z_flip6_256_mint'
    }
  ];

  // Filters
  selectedBrand = 'ALL';
  selectedRam = 'ALL';
  selectedStorage = 'ALL';
  selectedPriceRange = 'ALL';
  onlyInStock = false;
  onlyWishlist = false;
  onlyHotSale = false;
  sortBy = 'featured';

  readonly brands = ['ALL', 'Apple', 'Samsung', 'Xiaomi', 'OPPO', 'Google'];

  constructor() {
    effect(() => {
      // Lắng nghe ô tìm kiếm trên thanh Header đỏ CellphoneS
      const _kw = this.cpsState.globalSearch();
      this.applyFilters();
    });
  }

  ngOnInit(): void {
    this.loadStoreData();
    this.startTimers();
  }

  ngOnDestroy(): void {
    if (this.timerId) clearInterval(this.timerId);
    if (this.sliderId) clearInterval(this.sliderId);
  }

  loadStoreData(): void {
    this.loadingProducts = true;
    this.productError = '';

    this.productService.getProducts().subscribe({
      next: products => {
        this.allProducts = products.map(p => this.normalizeProductVnd(p));
        this.hotSaleProducts = this.allProducts.filter(p => p.flashSale).slice(0, 4);
        if (this.hotSaleProducts.length === 0) {
          this.hotSaleProducts = this.allProducts.slice(0, 4);
        }
        this.loadingProducts = false;
        this.applyFilters();
        this.loadInventoryForProducts(this.allProducts);
      },
      error: () => {
        this.loadingProducts = false;
        this.productError = 'Không thể kết nối Product Service qua API Gateway (:9000). Hãy kiểm tra Docker Compose.';
      }
    });

    this.orderService.getVouchers(true).subscribe({
      next: list => (this.vouchers = list),
      error: () => {}
    });
  }

  loadInventoryForProducts(products: Product[]): void {
    const skus = products.map(p => p.skuCode).filter(Boolean);
    this.productService.getBatchInventory(skus).subscribe({
      next: items => {
        const map: Record<string, InventoryItem> = {};
        for (const item of items) map[item.skuCode] = item;
        this.inventoryMap = map;
        if (this.onlyInStock) this.applyFilters();
      },
      error: () => {}
    });
  }

  seedDemoCatalog(): void {
    this.seedingCatalog = true;
    this.productService.seedCatalog().subscribe({
      next: products => {
        this.allProducts = products.map(p => this.normalizeProductVnd(p));
        this.hotSaleProducts = this.allProducts.filter(p => p.flashSale).slice(0, 4);
        this.seedingCatalog = false;
        this.applyFilters();
        this.loadInventoryForProducts(this.allProducts);
        this.showToast('Đã đồng bộ danh mục 10 mẫu điện thoại chính hãng VN/A chuẩn CellphoneS!');
      },
      error: () => {
        this.seedingCatalog = false;
        this.productError = 'Không thể đồng bộ danh mục mẫu.';
      }
    });
  }

  applyFilters(): void {
    const kw = this.cpsState.globalSearch().trim().toLowerCase();
    let result = this.allProducts.filter(p => {
      if (kw) {
        const hay = `${p.name} ${p.brand || ''} ${p.skuCode} ${p.chipset || ''} ${p.color || ''} ${p.description || ''}`.toLowerCase();
        if (!hay.includes(kw)) return false;
      }
      if (this.selectedBrand !== 'ALL' && (p.brand || '').toLowerCase() !== this.selectedBrand.toLowerCase()) {
        return false;
      }
      if (this.selectedRam !== 'ALL' && (p.ram || '').toLowerCase() !== this.selectedRam.toLowerCase()) {
        return false;
      }
      if (this.selectedStorage !== 'ALL' && (p.storage || '').toLowerCase() !== this.selectedStorage.toLowerCase()) {
        return false;
      }
      if (this.selectedPriceRange === 'UNDER_10M' && p.price >= 10000000) return false;
      if (this.selectedPriceRange === '10M_20M' && (p.price < 10000000 || p.price > 20000000)) return false;
      if (this.selectedPriceRange === '20M_30M' && (p.price <= 20000000 || p.price > 30000000)) return false;
      if (this.selectedPriceRange === 'OVER_30M' && p.price <= 30000000) return false;

      if (this.onlyInStock && this.stockQty(p) <= 0) return false;
      if (this.onlyWishlist && !this.cpsState.isWishlisted(p.skuCode)) return false;
      if (this.onlyHotSale && !p.flashSale) return false;
      return true;
    });

    result = [...result].sort((a, b) => {
      switch (this.sortBy) {
        case 'price_asc': return a.price - b.price;
        case 'price_desc': return b.price - a.price;
        case 'discount_desc': return this.discountPercent(b) - this.discountPercent(a);
        case 'rating_desc': return (b.averageRating || 0) - (a.averageRating || 0);
        default: return Number(Boolean(b.featured)) - Number(Boolean(a.featured));
      }
    });

    this.filteredProducts = result;
  }

  resetFilters(): void {
    this.cpsState.globalSearch.set('');
    this.selectedBrand = 'ALL';
    this.selectedRam = 'ALL';
    this.selectedStorage = 'ALL';
    this.selectedPriceRange = 'ALL';
    this.onlyInStock = false;
    this.onlyWishlist = false;
    this.onlyHotSale = false;
    this.sortBy = 'featured';
    this.applyFilters();
  }

  filterByMenuBrand(brand: string): void {
    this.onlyWishlist = false;
    this.onlyHotSale = false;
    this.selectedBrand = brand;
    this.applyFilters();
    document.getElementById('catalog-anchor')?.scrollIntoView({behavior: 'smooth'});
  }

  openBannerProduct(skuTarget: string): void {
    const found = this.allProducts.find(p => p.skuCode === skuTarget);
    if (found) {
      this.router.navigate(['/product', found.id || found.skuCode]);
    }
  }

  stockQty(product: Product): number {
    return this.inventoryMap[product.skuCode]?.quantity ?? 0;
  }

  hasInventoryLoaded(product: Product): boolean {
    return Boolean(this.inventoryMap[product.skuCode]);
  }

  discountPercent(product: Product): number {
    if (!product.originalPrice || product.originalPrice <= product.price) return 0;
    return Math.round(((product.originalPrice - product.price) / product.originalPrice) * 100);
  }

  brandGraphicClass(brand?: string): string {
    const b = (brand || '').toLowerCase();
    if (b.includes('apple')) return 'brand-apple';
    if (b.includes('samsung')) return 'brand-samsung';
    if (b.includes('xiaomi')) return 'brand-xiaomi';
    if (b.includes('oppo')) return 'brand-oppo';
    return 'brand-google';
  }

  toggleLike(product: Product): void {
    const added = this.cpsState.toggleWishlist(product.skuCode);
    this.showToast(added ? `❤️ Đã lưu ${product.name} vào danh sách Yêu thích!` : `Đã bỏ ${product.name} khỏi Yêu thích.`);
    if (this.onlyWishlist) this.applyFilters();
  }

  toggleCompare(product: Product): void {
    const res = this.cpsState.toggleCompare(product);
    if (res.full) {
      this.showToast('Thanh so sánh tối đa 3 máy. Hãy xóa bớt 1 máy để chọn thêm!');
    }
  }

  addToCart(product: Product): void {
    const stock = this.hasInventoryLoaded(product) ? this.stockQty(product) : undefined;
    if (stock !== undefined && stock <= 0) {
      this.showToast(`Mẫu ${product.name} hiện tạm hết hàng.`);
      return;
    }
    this.cartService.addToCart(product, 1, stock);
    this.showToast(`🛍️ Đã thêm ${product.name} vào giỏ hàng!`);
  }

  buyNow(product: Product): void {
    const stock = this.hasInventoryLoaded(product) ? this.stockQty(product) : undefined;
    if (stock !== undefined && stock <= 0) return;
    this.cartService.addToCart(product, 1, stock);
    this.router.navigateByUrl('/checkout');
  }

  saveVoucher(code: string): void {
    this.cartService.setVoucherCode(code);
    this.showToast(`🎟️ Đã lưu mã ${code}! Mã sẽ tự động điền ở bước Giỏ hàng & Thanh toán.`);
  }

  private normalizeProductVnd(p: Product): Product {
    if (p.price > 0 && p.price < 50000) {
      return {
        ...p,
        price: p.price * 25000,
        originalPrice: p.originalPrice && p.originalPrice < 50000 ? p.originalPrice * 25000 : p.price * 25000 * 1.1
      };
    }
    return p;
  }

  private startTimers(): void {
    this.timerId = setInterval(() => {
      if (this.remainingSeconds > 0) {
        this.remainingSeconds--;
      } else {
        this.remainingSeconds = 4 * 3600;
      }
      const h = Math.floor(this.remainingSeconds / 3600);
      const m = Math.floor((this.remainingSeconds % 3600) / 60);
      const s = this.remainingSeconds % 60;
      this.countdownHours = String(h).padStart(2, '0');
      this.countdownMinutes = String(m).padStart(2, '0');
      this.countdownSeconds = String(s).padStart(2, '0');
    }, 1000);

    this.sliderId = setInterval(() => {
      this.activeSlide = (this.activeSlide + 1) % this.bannerSlides.length;
    }, 5000);
  }

  private showToast(msg: string): void {
    this.toastMessage = msg;
    setTimeout(() => {
      if (this.toastMessage === msg) this.toastMessage = '';
    }, 3200);
  }
}
