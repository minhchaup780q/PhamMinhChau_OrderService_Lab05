package com.example.orderservice.service;

import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
@Service
public class OrderService {
    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private RestTemplate restTemplate;

    // Cấu hình IP từ thông tin bạn cung cấp
    private final String USER_SERVICE_URL = "http://172.16.33.169:8081/users/";
    private final String FOOD_SERVICE_URL = "http://172.16.33.175:8082/foods/"; // Sẽ thay khi có IP mới



    @Transactional
    public Order createOrder(OrderRequest request) {
        // 1. Gọi User Service để validate user [cite: 68]
//        Sử dụng userId từ FE gửi lên để gọi sang User Service. Nếu User không tồn tại
//        hoặc bị khóa, dừng ngay lập tức
        try {
            String userUrl = USER_SERVICE_URL + request.getUserId();
            Object userStatus = restTemplate.getForObject(userUrl, Object.class);
            if (userStatus == null) throw new RuntimeException("User không tồn tại!");
        } catch (Exception e) {
            throw new RuntimeException("Không thể kết nối tới User Service!");
        }
        System.out.println("Bypass User Service cho User ID: " + request.getUserId());

        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setStatus("PENDING");
        // Nên set thêm ngày tạo để tránh null ở DB
        order.setCreatedAt(java.time.LocalDateTime.now());

        List<OrderItem> details = request.getItems().stream().map(itemReq -> {
            String foodUrl = FOOD_SERVICE_URL + itemReq.getFoodId();

            Map<String, Object> foodInfo;
            try {
                // Gọi Food Service
                foodInfo = restTemplate.getForObject(foodUrl, Map.class);
            } catch (Exception e) {
                // Lỗi kết nối hoặc lỗi server bên máy Hảo
                throw new RuntimeException("Không thể kết nối tới Food Service cho món ID: " + itemReq.getFoodId());
            }

            // KIỂM TRA ID TỒN TẠI TẠI ĐÂY
            if (foodInfo == null || foodInfo.isEmpty()) {
                // Message này sẽ được GlobalExceptionHandler bắt và trả về Postman
                throw new RuntimeException("Food ID không tồn tại!");
            }

            // Lấy giá an toàn (tránh lỗi ép kiểu nếu giá là số nguyên)
            Double currentPrice = Double.valueOf(foodInfo.get("price").toString());

            OrderItem detail = new OrderItem();
            detail.setFoodId(itemReq.getFoodId());
            detail.setQuantity(itemReq.getQuantity());
            detail.setPrice(currentPrice);
            detail.setOrders(order);
            return detail;
        }).collect(Collectors.toList());

        order.setItems(details);
        order.setTotalPrice(details.stream().mapToDouble(i -> i.getPrice() * i.getQuantity()).sum());

        return orderRepository.save(order);
    }

    @Transactional
    public void updateOrderStatus(Long orderId, String status) {
        // 1. Tìm đơn hàng
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + orderId));

        // 2. Cập nhật trạng thái (ví dụ từ PENDING sang PAID)
        order.setStatus(status);

        // 3. Lưu lại vào DB
        orderRepository.save(order);

        // In log để demo cho thầy cô thấy kết nối liên thông
        System.out.println(">>> [ORDER-SERVICE] Đã cập nhật đơn hàng #" + orderId + " sang trạng thái: " + status);
    }

//    @Transactional
//    public Order createOrder(OrderRequest request) {
//
//
//        // In ra log để biết đang ở chế độ bypass (để demo cho giảng viên thấy)
//        System.out.println("Bypass User Service: Đang giả lập validate cho User ID: " + request.getUserId());
//
//        // 2. Tạo đối tượng Order
//        Order order = new Order();
//        order.setUserId(request.getUserId());
//        order.setStatus("PENDING"); // Mặc định là PENDING [cite: 22]
//
//        // 3. Xử lý từng món ăn trong đơn hàng
//        List<OrderItem> details = request.getItems().stream().map(itemReq -> {
//            // Gọi Food Service lấy giá món ăn [cite: 67]
//            String foodUrl = FOOD_SERVICE_URL + itemReq.getFoodId();
//
//            // Giả sử Food Service trả về object có chứa trường 'price'
//            Map<String, Object> foodInfo = restTemplate.getForObject(foodUrl, Map.class);
//
//
//            Double currentPrice = (Double) foodInfo.get("price");
//
//            OrderItem detail = new OrderItem();
//            detail.setFoodId(itemReq.getFoodId());
//            detail.setQuantity(itemReq.getQuantity());
//            detail.setPrice(currentPrice); // Lưu giá tại thời điểm đặt
//            detail.setOrders(order);
//            return detail;
//        }).collect(Collectors.toList());
//
//        order.setItems(details);
//        order.setTotalPrice(details.stream().mapToDouble(i -> i.getPrice() * i.getQuantity()).sum());
//
//        return orderRepository.save(order);
//    }

}
