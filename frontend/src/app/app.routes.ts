import {Routes} from '@angular/router';
import {HomePageComponent} from './pages/home-page/home-page.component';

export const routes: Routes = [
  {path: '', component: HomePageComponent},
  {
    path: 'product/:id',
    loadComponent: () => import('./pages/product-detail/product-detail.component').then(m => m.ProductDetailComponent)
  },
  {
    path: 'checkout',
    loadComponent: () => import('./pages/checkout-page/checkout-page.component').then(m => m.CheckoutPageComponent)
  },
  {
    path: 'orders',
    loadComponent: () => import('./pages/orders-page/orders-page.component').then(m => m.OrdersPageComponent)
  },
  {
    path: 'account',
    loadComponent: () => import('./pages/account-page/account-page.component').then(m => m.AccountPageComponent)
  },
  {
    path: 'admin',
    loadComponent: () => import('./pages/admin-page/admin-page.component').then(m => m.AdminPageComponent)
  },
  {path: 'add-product', redirectTo: 'admin', pathMatch: 'full'},
  {path: '**', redirectTo: ''}
];
