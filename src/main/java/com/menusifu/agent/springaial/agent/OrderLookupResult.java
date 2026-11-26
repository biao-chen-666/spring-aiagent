package com.menusifu.agent.springaial.agent;

import com.menusifu.agent.springaial.order.OrderInfo;

public record OrderLookupResult(
        boolean found,
        String message,
        OrderInfo order
) {

    public static OrderLookupResult found(OrderInfo order) {
        return new OrderLookupResult(true, "查询成功", order);
    }

    public static OrderLookupResult notFound() {
        return new OrderLookupResult(false, "当前商户下未找到该订单", null);
    }
}
