package com.menusifu.agent.springaial.agent;

import com.menusifu.agent.springaial.print.PrintSimulationScenario;
import com.menusifu.agent.springaial.print.PrintTaskService;
import com.menusifu.agent.springaial.security.TenantContext;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.support.ToolCallbacks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@Profile("!prod")
public class OrderDiagnosisAgentService {

    private static final Logger log = LoggerFactory.getLogger(OrderDiagnosisAgentService.class);

    private static final String SYSTEM_PROMPT = """
            你是订单问题诊断助手。
            根据用户问题和已有证据，选择必要的查询工具；不要猜测订单或打印任务数据。
            证据充分后停止调用工具并给出简洁结论。
            如果工具数据缺失，明确说明证据不足，并根据需要使用另一个工具补充信息。
            不要使用相同参数重复调用同一个工具。
            """;

    private final AgentLoopRunner agentLoopRunner;
    private final OrderTools orderTools;
    private final PrintTaskService printTaskService;
    private final TenantContext tenantContext;

    public OrderDiagnosisAgentService(AgentLoopRunner agentLoopRunner,
                                      OrderTools orderTools,
                                      PrintTaskService printTaskService,
                                      TenantContext tenantContext) {
        this.agentLoopRunner = agentLoopRunner;
        this.orderTools = orderTools;
        this.printTaskService = printTaskService;
        this.tenantContext = tenantContext;
    }

    public AgentRunResult diagnose(String message, PrintSimulationScenario scenario) {
        PrintSimulationScenario resolvedScenario = scenario == null
                ? PrintSimulationScenario.RANDOM
                : scenario;
        log.info("开始订单诊断: printScenario={}, userMessage={}",
                resolvedScenario,
                message);

        PrintTools printTools = new PrintTools(
                printTaskService,
                tenantContext,
                resolvedScenario
        );

        AgentRunResult result = agentLoopRunner.run(
                java.util.List.of(
                        new SystemMessage(SYSTEM_PROMPT),
                        new UserMessage(message)
                ),
                Arrays.asList(ToolCallbacks.from(orderTools, printTools)),
                AgentLoopPolicy.diagnosticDefaults()
        );

        log.info("订单诊断完成: printScenario={}, modelRounds={}, toolCalls={}",
                resolvedScenario,
                result.modelRounds(),
                result.toolCallCount());
        return result;
    }
}
