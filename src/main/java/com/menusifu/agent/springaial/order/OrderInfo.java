package com.menusifu.agent.springaial.order;

public record OrderInfo(
        Long orderId,
        Long merchantId,
        OrderStatus status,
        String remark
) {
}
