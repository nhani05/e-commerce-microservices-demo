import {Component, inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router, RouterLink, RouterLinkActive} from '@angular/router';
import {CartService} from '../../services/cart/cart.service';
import {CompareWishlistService} from '../../services/compare/compare-wishlist.service';
import {SessionService} from '../../services/session/session.service';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, FormsModule],
  templateUrl: './header.component.html',
  styleUrl: './header.component.css'
})
export class HeaderComponent {
  readonly cartService = inject(CartService);
  readonly sessionService = inject(SessionService);
  readonly cpsState = inject(CompareWishlistService);
  private readonly router = inject(Router);

  cityMenuOpen = false;
  readonly cities: Array<'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng'> = ['Hồ Chí Minh', 'Hà Nội', 'Đà Nẵng'];
  readonly hotKeywords = ['iPhone 16 Pro Max', 'S24 Ultra', 'Xiaomi 14', 'Z Flip6', 'Redmi Note 13'];

  onSearchInput(val: string): void {
    this.cpsState.globalSearch.set(val);
    if (this.router.url !== '/') {
      this.router.navigateByUrl('/');
    }
  }

  pickHotKeyword(kw: string): void {
    this.cpsState.globalSearch.set(kw);
    if (this.router.url !== '/') {
      this.router.navigateByUrl('/');
    }
  }

  chooseCity(city: 'Hồ Chí Minh' | 'Hà Nội' | 'Đà Nẵng'): void {
    this.cpsState.setCity(city);
    this.cityMenuOpen = false;
  }

  switchToCustomer(): void {
    this.sessionService.setMode('CUSTOMER');
    if (this.router.url.startsWith('/admin')) {
      this.router.navigateByUrl('/');
    }
  }

  switchToAdmin(): void {
    this.sessionService.setMode('ADMIN');
    this.router.navigateByUrl('/admin');
  }
}
