package com.menusifu.agent.springaial.order;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderServiceTest {

    private final OrderService orderService = new OrderService();

    @Test
    void shouldReturnOrderOwnedByMerchant() {
        assertThat(orderService.queryOrder(10001L, 80002L))
                .contains(new OrderInfo(80002L, 10001L, OrderStatus.FAILED, "下游服务调用超时"));
    }

    @Test
    void shouldNotExposeOrderOwnedByAnotherMerchant() {
        assertThat(orderService.queryOrder(10001L, 80003L)).isEmpty();
    }

    @Test
    void shouldReturnEmptyForUnknownOrder() {
        assertThat(orderService.queryOrder(10001L, 99999L)).isEmpty();
    }
}
