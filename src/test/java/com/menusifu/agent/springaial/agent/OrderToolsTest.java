package com.menusifu.agent.springaial.agent;

import com.menusifu.agent.springaial.order.OrderService;
import com.menusifu.agent.springaial.order.OrderStatus;
import com.menusifu.agent.springaial.security.TenantContext;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import static org.assertj.core.api.Assertions.assertThat;

class OrderToolsTest {

    private final TenantContext tenantContext = () -> 10001L;
    private final OrderTools orderTools = new OrderTools(new OrderService(), tenantContext);

    @Test
    void shouldExplainFailedOrderFromBusinessData() {
        OrderLookupResult result = orderTools.queryOrder(80002L);

        assertThat(result.found()).isTrue();
        assertThat(result.order().status()).isEqualTo(OrderStatus.FAILED);
        assertThat(result.order().remark()).isEqualTo("下游服务调用超时");
    }

    @Test
    void shouldUseTrustedTenantContextInsteadOfModelArgument() {
        OrderLookupResult result = orderTools.queryOrder(80003L);

        assertThat(result.found()).isFalse();
        assertThat(result.order()).isNull();
        assertThat(result.message()).isEqualTo("当前商户下未找到该订单");
    }

    @Test
    void shouldExposeQueryOrderToolSchemaToModel() {
        ToolCallback[] callbacks = ToolCallbacks.from(orderTools);

        assertThat(callbacks).hasSize(1);
        assertThat(callbacks[0].getToolDefinition().name()).isEqualTo("queryOrder");
        assertThat(callbacks[0].getToolDefinition().description()).contains("当前已认证商户");
        assertThat(callbacks[0].getToolDefinition().inputSchema()).contains("orderId");
    }
}
