import {Pipe, PipeTransform} from '@angular/core';

@Pipe({
  name: 'vnd',
  standalone: true
})
export class VndPipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    if (value == null || isNaN(Number(value))) {
      return '0₫';
    }
    let num = Number(value);
    if (num > 0 && num < 50000) {
      // Dự phòng trường hợp dữ liệu cũ lưu theo USD trước khi seed lại
      num = num * 25000;
    }
    return Math.round(num).toLocaleString('vi-VN') + '₫';
  }
}
