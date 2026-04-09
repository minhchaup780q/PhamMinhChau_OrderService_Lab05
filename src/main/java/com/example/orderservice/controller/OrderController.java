package com.example.orderservice.controller;


import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.entity.Order;
import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/orders")
@CrossOrigin(origins = "*") // Cho phép tất cả các nguồn truy cập vào API này
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;



    // Lấy danh sách đơn hàng [cite: 65]
    @GetMapping
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    // Tạo đơn hàng mới [cite: 64]
//    @PostMapping
//    public Order createOrder(@RequestBody Order order) {
//        // Gán ngược quan hệ cho từng item để JPA lưu đúng FK order_id
//        if (order.getItems() != null) {
//            order.getItems().forEach(item -> item.setOrders(order));
//        }
//        return orderRepository.save(order);
//    }

    @PostMapping
    public Order createOrder(@RequestBody OrderRequest request) {
        // Gọi Service để thực hiện luồng: Validate User -> Lấy giá Food -> Tính tổng -> Lưu DB [cite: 66, 67, 68]
        return orderService.createOrder(request);
    }

    // API dành cho Payment Service gọi sang để cập nhật trạng thái
    @PutMapping("/{id}/status")
    public void updateStatus(@PathVariable Long id, @RequestParam String status) {
        orderService.updateOrderStatus(id, status);
    }
}
