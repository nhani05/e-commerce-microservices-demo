import {Component} from '@angular/core';
import {RouterModule} from '@angular/router';
import {HeaderComponent} from './shared/header/header.component';
import {CartDrawerComponent} from './shared/cart-drawer/cart-drawer.component';
import {CompareBarComponent} from './shared/compare-bar/compare-bar.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterModule, HeaderComponent, CartDrawerComponent, CompareBarComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  title = 'cellphones-microservices-store';
}
