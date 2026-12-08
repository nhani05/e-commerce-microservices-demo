import {Injectable, computed, signal} from '@angular/core';
import {CartItem} from '../../model/order';
import {Product} from '../../model/product';

const CART_STORAGE_KEY = 'cps_cart_v2';
const VOUCHER_STORAGE_KEY = 'cps_voucher_v2';

export interface CheckoutDraftOptions {
  paymentPlan: 'FULL' | 'INSTALLMENT_0';
  installmentMonths: number;
  warrantyPackage: string;
  warrantyFee: number;
  tradeInDevice: string;
  tradeInEstimate: number;
}

@Injectable({
  providedIn: 'root'
})
export class CartService {
  readonly items = signal<CartItem[]>(this.loadCart());
  readonly drawerOpen = signal<boolean>(false);
  readonly selectedVoucherCode = signal<string>(localStorage.getItem(VOUCHER_STORAGE_KEY) || '');

  readonly checkoutOptions = signal<CheckoutDraftOptions>({
    paymentPlan: 'FULL',
    installmentMonths: 0,
    warrantyPackage: 'Bảo hành chính hãng tiêu chuẩn',
    warrantyFee: 0,
    tradeInDevice: '',
    tradeInEstimate: 0
  });

  readonly totalItems = computed(() =>
    this.items().reduce((sum, item) => sum + item.quantity, 0)
  );

  readonly subtotal = computed(() =>
    this.items().reduce((sum, item) => {
      const unitPrice = item.product.price < 50000 ? item.product.price * 25000 : item.product.price;
      return sum + unitPrice * item.quantity;
    }, 0)
  );

  openDrawer(): void {
    this.drawerOpen.set(true);
  }

  closeDrawer(): void {
    this.drawerOpen.set(false);
  }

  updateCheckoutOptions(patch: Partial<CheckoutDraftOptions>): void {
    this.checkoutOptions.set({...this.checkoutOptions(), ...patch});
  }

  setVoucherCode(code: string): void {
    const clean = code.trim().toUpperCase();
    this.selectedVoucherCode.set(clean);
    if (clean) {
      localStorage.setItem(VOUCHER_STORAGE_KEY, clean);
    } else {
      localStorage.removeItem(VOUCHER_STORAGE_KEY);
    }
  }

  addToCart(product: Product, quantity = 1, maxStock?: number): void {
    const normalizedPrice = product.price < 50000 ? product.price * 25000 : product.price;
    const normalizedProduct: Product = {...product, price: normalizedPrice};
    const qtyToAdd = Math.max(1, Math.floor(quantity));
    const current = [...this.items()];
    const index = current.findIndex(i => i.product.skuCode === normalizedProduct.skuCode);

    if (index >= 0) {
      let nextQty = current[index].quantity + qtyToAdd;
      if (maxStock != null && maxStock > 0) {
        nextQty = Math.min(nextQty, maxStock);
      }
      current[index] = {product: normalizedProduct, quantity: nextQty};
    } else {
      const capped = maxStock != null && maxStock > 0 ? Math.min(qtyToAdd, maxStock) : qtyToAdd;
      current.push({product: normalizedProduct, quantity: capped});
    }
    this.persist(current);
  }

  updateQuantity(skuCode: string, quantity: number, maxStock?: number): void {
    if (quantity <= 0) {
      this.removeItem(skuCode);
      return;
    }
    let capped = Math.floor(quantity);
    if (maxStock != null && maxStock > 0) {
      capped = Math.min(capped, maxStock);
    }
    const updated = this.items().map(i =>
      i.product.skuCode === skuCode ? {...i, quantity: capped} : i
    );
    this.persist(updated);
  }

  removeItem(skuCode: string): void {
    const updated = this.items().filter(i => i.product.skuCode !== skuCode);
    this.persist(updated);
  }

  clearCart(): void {
    this.persist([]);
    this.setVoucherCode('');
    this.checkoutOptions.set({
      paymentPlan: 'FULL',
      installmentMonths: 0,
      warrantyPackage: 'Bảo hành chính hãng tiêu chuẩn',
      warrantyFee: 0,
      tradeInDevice: '',
      tradeInEstimate: 0
    });
  }

  private persist(items: CartItem[]): void {
    this.items.set(items);
    localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(items));
  }

  private loadCart(): CartItem[] {
    try {
      const raw = localStorage.getItem(CART_STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed)) return parsed;
      }
    } catch {}
    return [];
  }
}
