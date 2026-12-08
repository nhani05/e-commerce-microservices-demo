import {Component, inject} from '@angular/core';
import {RouterLink} from '@angular/router';
import {CartService} from '../../services/cart/cart.service';
import {CompareWishlistService} from '../../services/compare/compare-wishlist.service';
import {VndPipe} from '../pipes/vnd.pipe';

@Component({
  selector: 'app-compare-bar',
  standalone: true,
  imports: [RouterLink, VndPipe],
  templateUrl: './compare-bar.component.html'
})
export class CompareBarComponent {
  readonly cpsState = inject(CompareWishlistService);
  readonly cartService = inject(CartService);
}
