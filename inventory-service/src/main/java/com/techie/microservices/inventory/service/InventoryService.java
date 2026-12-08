package com.techie.microservices.inventory.service;

import com.techie.microservices.inventory.dto.InventoryResponse;
import com.techie.microservices.inventory.dto.StockAdjustmentItem;
import com.techie.microservices.inventory.model.Inventory;
import com.techie.microservices.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    public boolean isInStock(String skuCode, Integer quantity) {
        log.info("Start -- Checking stock for skuCode {}, quantity {}", skuCode, quantity);
        boolean isInStock = inventoryRepository.existsBySkuCodeAndQuantityIsGreaterThanEqual(skuCode, quantity);
        log.info("End -- Product skuCode {}, quantity {}, is in stock: {}", skuCode, quantity, isInStock);
        return isInStock;
    }

    public List<InventoryResponse> getAllInventory() {
        return inventoryRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Inventory::getSkuCode))
                .map(this::toResponse)
                .toList();
    }

    public InventoryResponse getBySkuCode(String skuCode) {
        return inventoryRepository.findFirstBySkuCode(skuCode)
                .map(this::toResponse)
                .orElseGet(() -> new InventoryResponse(null, skuCode, 0, "OUT_OF_STOCK"));
    }

    public List<InventoryResponse> getBatchInventory(List<String> skuCodes) {
        if (skuCodes == null || skuCodes.isEmpty()) {
            return getAllInventory();
        }
        Map<String, Inventory> found = inventoryRepository.findBySkuCodeIn(skuCodes)
                .stream()
                .collect(Collectors.toMap(Inventory::getSkuCode, Function.identity(), (a, b) -> a));

        return skuCodes.stream()
                .distinct()
                .map(code -> found.containsKey(code)
                        ? toResponse(found.get(code))
                        : new InventoryResponse(null, code, 0, "OUT_OF_STOCK"))
                .toList();
    }

    @Transactional
    public InventoryResponse upsertStock(String skuCode, Integer quantity) {
        if (skuCode == null || skuCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã SKU không hợp lệ");
        }
        if (quantity == null || quantity < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng tồn kho không được âm");
        }
        String normalizedSku = skuCode.trim();
        Inventory inventory = inventoryRepository.findFirstBySkuCode(normalizedSku)
                .orElseGet(() -> new Inventory(null, normalizedSku, 0));
        inventory.setQuantity(quantity);
        Inventory saved = inventoryRepository.save(inventory);
        log.info("Inventory updated for {}: quantity={}", normalizedSku, quantity);
        return toResponse(saved);
    }

    @Transactional
    public List<InventoryResponse> deductStock(List<StockAdjustmentItem> items) {
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Danh sách trừ kho trống");
        }
        List<Inventory> recordsToSave = new ArrayList<>();
        for (StockAdjustmentItem item : items) {
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng đặt phải lớn hơn 0");
            }
            Inventory inventory = inventoryRepository.findFirstBySkuCode(item.skuCode())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Sản phẩm SKU " + item.skuCode() + " chưa có trong kho"
                    ));
            int current = inventory.getQuantity() == null ? 0 : inventory.getQuantity();
            if (current < item.quantity()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Sản phẩm " + item.skuCode() + " không đủ tồn kho (hiện còn " + current + " máy)"
                );
            }
            inventory.setQuantity(current - item.quantity());
            recordsToSave.add(inventory);
        }
        List<Inventory> saved = inventoryRepository.saveAll(recordsToSave);
        log.info("Deducted stock for {} SKU items", saved.size());
        return saved.stream().map(this::toResponse).toList();
    }

    @Transactional
    public List<InventoryResponse> restoreStock(List<StockAdjustmentItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<Inventory> recordsToSave = new ArrayList<>();
        for (StockAdjustmentItem item : items) {
            if (item.skuCode() == null || item.quantity() == null || item.quantity() <= 0) {
                continue;
            }
            Inventory inventory = inventoryRepository.findFirstBySkuCode(item.skuCode())
                    .orElseGet(() -> new Inventory(null, item.skuCode(), 0));
            int current = inventory.getQuantity() == null ? 0 : inventory.getQuantity();
            inventory.setQuantity(current + item.quantity());
            recordsToSave.add(inventory);
        }
        List<Inventory> saved = inventoryRepository.saveAll(recordsToSave);
        log.info("Restored stock for {} SKU items", saved.size());
        return saved.stream().map(this::toResponse).toList();
    }

    private InventoryResponse toResponse(Inventory inventory) {
        int qty = inventory.getQuantity() == null ? 0 : inventory.getQuantity();
        String status = qty <= 0 ? "OUT_OF_STOCK" : (qty <= 5 ? "LOW_STOCK" : "IN_STOCK");
        return new InventoryResponse(inventory.getId(), inventory.getSkuCode(), qty, status);
    }
}
