import {Component, inject} from '@angular/core';
import {FormBuilder, ReactiveFormsModule, Validators} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {Product} from '../../model/product';
import {ProductService} from '../../services/product/product.service';

@Component({
  selector: 'app-add-product',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './add-product.component.html',
  styleUrl: './add-product.component.css'
})
export class AddProductComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly productService = inject(ProductService);

  saving = false;
  productCreated = false;
  errorMessage = '';

  readonly addProductForm = this.formBuilder.group({
    skuCode: ['', [Validators.required, Validators.pattern(/^[a-z0-9_]+$/)]],
    name: ['', [Validators.required, Validators.minLength(3)]],
    description: ['', [Validators.required, Validators.minLength(10)]],
    price: [0, [Validators.required, Validators.min(1)]],
    brand: ['', Validators.required],
    storage: ['128GB', Validators.required],
    ram: ['8GB', Validators.required],
    color: ['', Validators.required]
  });

  onSubmit(): void {
    if (this.addProductForm.invalid || this.saving) {
      this.addProductForm.markAllAsTouched();
      return;
    }

    const value = this.addProductForm.getRawValue();
    const product: Product = {
      skuCode: value.skuCode!.trim(),
      name: value.name!.trim(),
      description: value.description!.trim(),
      price: Number(value.price),
      brand: value.brand!.trim(),
      storage: value.storage!.trim(),
      ram: value.ram!.trim(),
      color: value.color!.trim()
    };

    this.saving = true;
    this.errorMessage = '';
    this.productService.createProduct(product).subscribe({
      next: () => {
        this.productCreated = true;
        this.saving = false;
        this.addProductForm.reset({skuCode: '', name: '', description: '', price: 0, brand: '', storage: '128GB', ram: '8GB', color: ''});
      },
      error: () => {
        this.errorMessage = 'Không thể tạo sản phẩm. Hãy kiểm tra Product Service và thử lại.';
        this.saving = false;
      }
    });
  }
}
