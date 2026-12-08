package com.techie.microservices.order.controller;

import com.techie.microservices.order.dto.*;
import com.techie.microservices.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public String placeOrder(@RequestBody OrderRequest orderRequest) {
        orderService.placeOrder(orderRequest);
        return "Order Placed Successfully";
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@RequestBody CheckoutRequest checkoutRequest) {
        return orderService.checkout(checkoutRequest);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<OrderResponse> getAllOrders(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String status
    ) {
        return orderService.getOrders(email, status);
    }

    @GetMapping("/stats")
    @ResponseStatus(HttpStatus.OK)
    public OrderStatsResponse getOrderStats() {
        return orderService.getStats();
    }

    @GetMapping("/{ref}")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponse getOrderByRef(@PathVariable String ref) {
        return orderService.getOrderByRef(ref);
    }

    @PutMapping("/{id}/status")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponse updateOrderStatus(
            @PathVariable Long id,
            @RequestBody OrderStatusUpdateRequest request
    ) {
        return orderService.updateOrderStatus(id, request);
    }
}
