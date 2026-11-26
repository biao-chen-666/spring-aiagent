package com.menusifu.agent.springaial.order;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {

    private final Map<Long, OrderInfo> orders = Map.of(
            80001L, new OrderInfo(80001L, 10001L, OrderStatus.COMPLETED, "订单已完成"),
            80002L, new OrderInfo(80002L, 10001L, OrderStatus.FAILED, "下游服务调用超时"),
            80003L, new OrderInfo(80003L, 20002L, OrderStatus.COMPLETED, "其他商户订单")
    );

    /**
     * 同时按商户和订单查询。跨商户订单与不存在订单返回相同结果，避免泄露数据是否存在。
     */
    public Optional<OrderInfo> queryOrder(Long merchantId, Long orderId) {
        if (merchantId == null || orderId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(orders.get(orderId))
                .filter(order -> merchantId.equals(order.merchantId()));
    }
}
