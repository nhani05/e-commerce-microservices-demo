package com.techie.microservices.inventory.controller;

import com.techie.microservices.inventory.dto.InventoryResponse;
import com.techie.microservices.inventory.dto.InventoryUpdateRequest;
import com.techie.microservices.inventory.dto.StockAdjustmentItem;
import com.techie.microservices.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventoryService;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public boolean isInStock(@RequestParam String skuCode, @RequestParam Integer quantity) {
        return inventoryService.isInStock(skuCode, quantity);
    }

    @GetMapping("/all")
    @ResponseStatus(HttpStatus.OK)
    public List<InventoryResponse> getAllInventory() {
        return inventoryService.getAllInventory();
    }

    @GetMapping("/sku/{skuCode}")
    @ResponseStatus(HttpStatus.OK)
    public InventoryResponse getBySkuCode(@PathVariable String skuCode) {
        return inventoryService.getBySkuCode(skuCode);
    }

    @GetMapping("/batch")
    @ResponseStatus(HttpStatus.OK)
    public List<InventoryResponse> getBatchInventory(@RequestParam(required = false) List<String> skuCodes) {
        return inventoryService.getBatchInventory(skuCodes);
    }

    @PutMapping("/{skuCode}")
    @ResponseStatus(HttpStatus.OK)
    public InventoryResponse updateStock(@PathVariable String skuCode, @RequestBody InventoryUpdateRequest request) {
        return inventoryService.upsertStock(skuCode, request.quantity());
    }

    @PostMapping("/deduct")
    @ResponseStatus(HttpStatus.OK)
    public List<InventoryResponse> deductStock(@RequestBody List<StockAdjustmentItem> items) {
        return inventoryService.deductStock(items);
    }

    @PostMapping("/restore")
    @ResponseStatus(HttpStatus.OK)
    public List<InventoryResponse> restoreStock(@RequestBody List<StockAdjustmentItem> items) {
        return inventoryService.restoreStock(items);
    }
}
