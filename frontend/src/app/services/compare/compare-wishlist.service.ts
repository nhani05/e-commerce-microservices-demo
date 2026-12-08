import {Injectable, signal} from '@angular/core';
import {Product} from '../../model/product';

const WISHLIST_KEY = 'cps_wishlist_skus_v1';
const CITY_KEY = 'cps_selected_city_v1';

@Injectable({
  providedIn: 'root'
})
export class CompareWishlistService {
  readonly compareList = signal<Product[]>([]);
  readonly compareModalOpen = signal<boolean>(false);
  readonly wishlistSkus = signal<string[]>(this.loadWishlist());
  readonly selectedCity = signal<'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng'>(this.loadCity());
  readonly globalSearch = signal<string>('');

  readonly storesByCity: Record<string, string[]> = {
    'Hồ Chí Minh': [
      '134 Nguyễn Thái Học, P. Phạm Ngũ Lão, Quận 1, TP.HCM',
      '218-220 Trần Quang Khải, P. Tân Định, Quận 1, TP.HCM',
      '55B Trần Quang Khải, Quận 1, TP.HCM',
      '377-379 Điện Biên Phủ, Quận Bình Thạnh, TP.HCM'
    ],
    'Hà Nội': [
      '21 Thái Hà, Phường Trung Liệt, Quận Đống Đa, Hà Nội',
      '117 Thái Hà, Quận Đống Đa, Hà Nội',
      '524 Bạch Mai, Quận Hai Bà Trưng, Hà Nội',
      '278 Cầu Giấy, Quận Cầu Giấy, Hà Nội'
    ],
    'Đà Nẵng': [
      '369 Nguyễn Văn Linh, Quận Thanh Khê, Đà Nẵng',
      '237 Điện Biên Phủ, Quận Thanh Khê, Đà Nẵng'
    ]
  };

  setCity(city: 'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng'): void {
    this.selectedCity.set(city);
    localStorage.setItem(CITY_KEY, city);
  }

  toggleWishlist(skuCode: string): boolean {
    const current = [...this.wishlistSkus()];
    const idx = current.indexOf(skuCode);
    let added = false;
    if (idx >= 0) {
      current.splice(idx, 1);
    } else {
      current.push(skuCode);
      added = true;
    }
    this.wishlistSkus.set(current);
    localStorage.setItem(WISHLIST_KEY, JSON.stringify(current));
    return added;
  }

  isWishlisted(skuCode: string): boolean {
    return this.wishlistSkus().includes(skuCode);
  }

  toggleCompare(product: Product): {added: boolean; full: boolean} {
    const current = [...this.compareList()];
    const idx = current.findIndex(p => p.skuCode === product.skuCode);
    if (idx >= 0) {
      current.splice(idx, 1);
      this.compareList.set(current);
      return {added: false, full: false};
    }
    if (current.length >= 3) {
      return {added: false, full: true};
    }
    current.push(product);
    this.compareList.set(current);
    return {added: true, full: false};
  }

  isInCompare(skuCode: string): boolean {
    return this.compareList().some(p => p.skuCode === skuCode);
  }

  removeFromCompare(skuCode: string): void {
    this.compareList.set(this.compareList().filter(p => p.skuCode !== skuCode));
  }

  clearCompare(): void {
    this.compareList.set([]);
    this.compareModalOpen.set(false);
  }

  private loadWishlist(): string[] {
    try {
      const raw = localStorage.getItem(WISHLIST_KEY);
      return raw ? JSON.parse(raw) : [];
    } catch {
      return [];
    }
  }

  private loadCity(): 'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng' {
    const raw = localStorage.getItem(CITY_KEY);
    if (raw === 'Hà Nội' || raw === 'Đà Nẵng') return raw;
    return 'Hồ Chí Minh';
  }
}
