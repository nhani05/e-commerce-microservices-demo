package com.techie.microservices.order.controller;

import com.techie.microservices.order.dto.VoucherDtos.VoucherRequest;
import com.techie.microservices.order.dto.VoucherDtos.VoucherValidateRequest;
import com.techie.microservices.order.dto.VoucherDtos.VoucherValidateResponse;
import com.techie.microservices.order.model.Voucher;
import com.techie.microservices.order.service.VoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/voucher")
@RequiredArgsConstructor
public class VoucherController {

    private final VoucherService voucherService;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<Voucher> getVouchers(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return voucherService.getVouchers(activeOnly);
    }

    @PostMapping("/validate")
    @ResponseStatus(HttpStatus.OK)
    public VoucherValidateResponse validateVoucher(@RequestBody VoucherValidateRequest request) {
        return voucherService.validate(request.code(), request.subtotal());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Voucher createVoucher(@RequestBody VoucherRequest request) {
        return voucherService.createVoucher(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Voucher updateVoucher(@PathVariable Long id, @RequestBody VoucherRequest request) {
        return voucherService.updateVoucher(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVoucher(@PathVariable Long id) {
        voucherService.deleteVoucher(id);
    }
}
