package com.menusifu.agent.springaial.agent;

import com.menusifu.agent.springaial.order.OrderService;
import com.menusifu.agent.springaial.security.TenantContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class OrderTools {

    private final OrderService orderService;
    private final TenantContext tenantContext;

    public OrderTools(OrderService orderService, TenantContext tenantContext) {
        this.orderService = orderService;
        this.tenantContext = tenantContext;
    }

    @Tool(description = "查询当前已认证商户的订单状态和备注。回答订单状态、失败原因等问题时必须调用此工具")
    public OrderLookupResult queryOrder(
            @ToolParam(description = "要查询的订单 ID，只能来自用户问题") Long orderId) {
        Long merchantId = tenantContext.getCurrentMerchantId();
        return orderService.queryOrder(merchantId, orderId)
                .map(OrderLookupResult::found)
                .orElseGet(OrderLookupResult::notFound);
    }
}
