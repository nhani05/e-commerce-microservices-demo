import {Component, OnInit, inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {AccountProfile, Order, Voucher, VoucherValidateResponse} from '../../model/order';
import {CartService} from '../../services/cart/cart.service';
import {CompareWishlistService} from '../../services/compare/compare-wishlist.service';
import {OrderService} from '../../services/order/order.service';
import {SessionService} from '../../services/session/session.service';
import {VndPipe} from '../../shared/pipes/vnd.pipe';

@Component({
  selector: 'app-checkout-page',
  standalone: true,
  imports: [FormsModule, RouterLink, VndPipe],
  templateUrl: './checkout-page.component.html'
})
export class CheckoutPageComponent implements OnInit {
  readonly cartService = inject(CartService);
  readonly sessionService = inject(SessionService);
  readonly cpsState = inject(CompareWishlistService);
  private readonly orderService = inject(OrderService);

  step: 1 | 2 = 1;

  // Step 1: Receiver & Delivery Method
  firstName = '';
  lastName = '';
  email = '';
  phone = '';
  deliveryMode: 'STORE_PICKUP' | 'FAST_2H' | 'HOME_DELIVERY' = 'FAST_2H';
  pickupCity: 'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng' = 'Hồ Chí Minh';
  pickupStore = '';
  shippingAddress = '';
  note = '';

  // Step 2: Payment, Warranty, Voucher & Installment
  paymentPlan: 'FULL' | 'INSTALLMENT_0' = 'FULL';
  installmentMonths = 6;
  paymentMethod = 'COD';
  warrantyPackage = 'Bảo hành chính hãng tiêu chuẩn';
  warrantyFee = 0;
  tradeInDevice = '';
  tradeInEstimate = 0;

  voucherInput = '';
  vouchers: Voucher[] = [];
  voucherResult: VoucherValidateResponse | null = null;
  submitting = false;
  errorMsg = '';
  placedOrder: Order | null = null;

  readonly paymentMethods = [
    {id: 'COD', icon: '💵', label: 'Thanh toán khi nhận hàng / tại cửa hàng', desc: 'Kiểm tra nguyên seal VN/A trước khi thanh toán'},
    {id: 'VIETQR', icon: '🏦', label: 'Chuyển khoản ngân hàng qua mã VietQR', desc: 'Xác nhận tự động 24/7, miễn phí giao dịch'},
    {id: 'VNPAY', icon: '💳', label: 'Cổng VNPAY-QR / Thẻ ATM / Visa / Mastercard', desc: 'Hỗ trợ hơn 35 ngân hàng nội địa & quốc tế'},
    {id: 'MOMO', icon: '📱', label: 'Ví điện tử MoMo', desc: 'Quét mã siêu tốc trong 5 giây'}
  ];

  readonly warrantyChoices = [
    {name: 'Bảo hành chính hãng tiêu chuẩn', fee: 0},
    {name: 'Bảo hành 1 đổi 1 VIP 12 tháng', fee: 990000},
    {name: 'Bảo hành Rơi vỡ - Ngấm nước S24+ (12 tháng)', fee: 1490000}
  ];

  ngOnInit(): void {
    this.fillFromProfile(this.sessionService.currentProfile());
    this.pickupCity = this.cpsState.selectedCity();
    this.pickupStore = this.cpsState.storesByCity[this.pickupCity][0];

    const draft = this.cartService.checkoutOptions();
    this.paymentPlan = draft.paymentPlan;
    this.installmentMonths = draft.installmentMonths || 6;
    this.warrantyPackage = draft.warrantyPackage;
    this.warrantyFee = draft.warrantyFee;
    this.tradeInDevice = draft.tradeInDevice;
    this.tradeInEstimate = draft.tradeInEstimate;
    if (this.paymentPlan === 'INSTALLMENT_0') {
      this.paymentMethod = 'VNPAY';
    }

    this.voucherInput = this.cartService.selectedVoucherCode();
    if (this.voucherInput && this.cartService.items().length > 0) {
      this.applyVoucher(this.voucherInput);
    }
    this.orderService.getVouchers(true).subscribe({
      next: list => (this.vouchers = list),
      error: () => {}
    });
  }

  fillFromProfile(profile: AccountProfile): void {
    this.sessionService.setProfile(profile, false);
    this.firstName = profile.firstName || '';
    this.lastName = profile.lastName || '';
    this.email = profile.email || '';
    this.phone = profile.phone || '';
    this.shippingAddress = profile.address || '';
  }

  onCityChange(city: 'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng'): void {
    this.pickupCity = city;
    this.pickupStore = this.cpsState.storesByCity[city][0] || '';
  }

  selectWarranty(choice: {name: string; fee: number}): void {
    this.warrantyPackage = choice.name;
    this.warrantyFee = choice.fee;
  }

  goToStep2(): void {
    if (!this.firstName.trim() || !this.phone.trim() || !this.email.trim()) {
      this.errorMsg = 'Vui lòng nhập đầy đủ Họ tên, Số điện thoại và Email nhận hóa đơn điện tử.';
      return;
    }
    if (this.deliveryMode !== 'STORE_PICKUP' && !this.shippingAddress.trim()) {
      this.errorMsg = 'Vui lòng nhập địa chỉ giao hàng tận nơi.';
      return;
    }
    this.errorMsg = '';
    this.step = 2;
    window.scrollTo({top: 0, behavior: 'smooth'});
  }

  applyVoucher(code?: string): void {
    const clean = (code ?? this.voucherInput).trim().toUpperCase();
    this.voucherInput = clean;
    if (!clean) {
      this.voucherResult = null;
      this.cartService.setVoucherCode('');
      return;
    }
    this.orderService.validateVoucher(clean, this.cartService.subtotal()).subscribe({
      next: res => {
        this.voucherResult = res;
        if (res.valid) this.cartService.setVoucherCode(res.code);
      }
    });
  }

  get smemberDiscount(): number {
    return this.sessionService.smemberDiscountFor(this.cartService.subtotal());
  }

  get voucherDiscount(): number {
    return this.voucherResult?.valid ? this.voucherResult.discountAmount : 0;
  }

  get finalTotal(): number {
    return Math.max(
      0,
      this.cartService.subtotal() + this.warrantyFee - this.smemberDiscount - this.voucherDiscount
    );
  }

  get monthlyPay(): number {
    return this.installmentMonths > 0 ? Math.round(this.finalTotal / this.installmentMonths) : this.finalTotal;
  }

  submitOrder(): void {
    if (this.cartService.items().length === 0) return;
    this.submitting = true;
    this.errorMsg = '';

    this.orderService.checkout({
      firstName: this.firstName.trim(),
      lastName: this.lastName.trim(),
      email: this.email.trim(),
      phone: this.phone.trim(),
      shippingAddress: this.deliveryMode === 'STORE_PICKUP' ? this.pickupStore : this.shippingAddress.trim(),
      deliveryType: this.deliveryMode,
      pickupStore: this.deliveryMode === 'STORE_PICKUP' ? `${this.pickupCity} - ${this.pickupStore}` : undefined,
      paymentMethod: this.deliveryMode === 'STORE_PICKUP' && this.paymentMethod === 'COD' ? 'STORE_PAY' : this.paymentMethod,
      paymentPlan: this.paymentPlan,
      installmentMonths: this.paymentPlan === 'INSTALLMENT_0' ? this.installmentMonths : 0,
      warrantyPackage: this.warrantyFee > 0 ? this.warrantyPackage : undefined,
      warrantyFee: this.warrantyFee,
      tradeInDevice: this.tradeInDevice || undefined,
      tradeInEstimate: this.tradeInEstimate || 0,
      smemberTier: this.sessionService.smemberTier(),
      voucherCode: this.voucherResult?.valid ? this.voucherResult.code : undefined,
      note: this.note.trim() || undefined,
      items: this.cartService.items().map(i => ({
        skuCode: i.product.skuCode,
        productName: i.product.name,
        price: i.product.price,
        quantity: i.quantity,
        color: i.product.color,
        storage: i.product.storage
      }))
    }).subscribe({
      next: order => {
        this.submitting = false;
        this.placedOrder = order;
        this.cartService.clearCart();
        window.scrollTo({top: 0, behavior: 'smooth'});
      },
      error: err => {
        this.submitting = false;
        this.errorMsg = err?.error?.message || 'Đặt hàng chưa thành công (tồn kho không đủ). Vui lòng kiểm tra lại số lượng!';
      }
    });
  }
}
