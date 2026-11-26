package com.menusifu.agent.springaial.agent;

import com.menusifu.agent.springaial.print.PrintSimulationScenario;
import com.menusifu.agent.springaial.print.PrintTaskLookupResult;
import com.menusifu.agent.springaial.print.PrintTaskService;
import com.menusifu.agent.springaial.security.TenantContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class PrintTools {

    private final PrintTaskService printTaskService;
    private final TenantContext tenantContext;
    private final PrintSimulationScenario scenario;

    public PrintTools(PrintTaskService printTaskService,
                      TenantContext tenantContext,
                      PrintSimulationScenario scenario) {
        this.printTaskService = printTaskService;
        this.tenantContext = tenantContext;
        this.scenario = scenario == null ? PrintSimulationScenario.RANDOM : scenario;
    }

    @Tool(description = "查询订单的打印任务状态、失败原因和重试次数。排查订单未打印问题时使用")
    public PrintTaskLookupResult queryPrintTask(
            @ToolParam(description = "要查询打印任务的订单 ID，只能来自用户问题或订单查询结果")
            Long orderId) {
        return printTaskService.queryPrintTask(
                tenantContext.getCurrentMerchantId(),
                orderId,
                scenario
        );
    }
}
