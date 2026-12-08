import {Component, computed, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router} from '@angular/router';
import {VoucherValidateResponse} from '../../model/order';
import {CartService} from '../../services/cart/cart.service';
import {OrderService} from '../../services/order/order.service';
import {SessionService} from '../../services/session/session.service';
import {VndPipe} from '../pipes/vnd.pipe';

@Component({
  selector: 'app-cart-drawer',
  standalone: true,
  imports: [FormsModule, VndPipe],
  templateUrl: './cart-drawer.component.html'
})
export class CartDrawerComponent {
  readonly cartService = inject(CartService);
  readonly sessionService = inject(SessionService);
  private readonly orderService = inject(OrderService);
  private readonly router = inject(Router);

  voucherInput = this.cartService.selectedVoucherCode();
  voucherFeedback = signal<VoucherValidateResponse | null>(null);
  checkingVoucher = signal<boolean>(false);

  readonly quickVouchers = ['CPS500K', 'SMEMBER1TR', 'HSSV300K', 'SUPER5'];

  readonly smemberDiscount = computed(() =>
    this.sessionService.smemberDiscountFor(this.cartService.subtotal())
  );

  readonly estimatedFinal = computed(() => {
    const sub = this.cartService.subtotal();
    const vDisc = this.voucherFeedback()?.valid ? this.voucherFeedback()!.discountAmount : 0;
    const wFee = this.cartService.checkoutOptions().warrantyFee || 0;
    return Math.max(0, sub + wFee - vDisc - this.smemberDiscount());
  });

  applyVoucher(code?: string): void {
    const target = (code ?? this.voucherInput).trim().toUpperCase();
    this.voucherInput = target;
    if (!target) {
      this.cartService.setVoucherCode('');
      this.voucherFeedback.set(null);
      return;
    }
    this.checkingVoucher.set(true);
    this.orderService.validateVoucher(target, this.cartService.subtotal()).subscribe({
      next: res => {
        this.checkingVoucher.set(false);
        this.voucherFeedback.set(res);
        if (res.valid) {
          this.cartService.setVoucherCode(res.code);
        }
      },
      error: () => {
        this.checkingVoucher.set(false);
      }
    });
  }

  proceedToCheckout(): void {
    this.cartService.closeDrawer();
    this.router.navigateByUrl('/checkout');
  }
}
