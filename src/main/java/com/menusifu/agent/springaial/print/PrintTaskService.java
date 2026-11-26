package com.menusifu.agent.springaial.print;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Profile("!prod")
public class PrintTaskService {

    private static final List<PrintSimulationScenario> RANDOM_SCENARIOS = List.of(
            PrintSimulationScenario.COMPLETE_SUCCESS,
            PrintSimulationScenario.COMPLETE_FAILED,
            PrintSimulationScenario.PENDING,
            PrintSimulationScenario.INCOMPLETE,
            PrintSimulationScenario.NOT_FOUND
    );

    public PrintTaskLookupResult queryPrintTask(Long merchantId,
                                                Long orderId,
                                                PrintSimulationScenario requestedScenario) {
        PrintSimulationScenario scenario = resolveScenario(requestedScenario);
        long taskId = 900_000L + orderId;

        return switch (scenario) {
            case COMPLETE_SUCCESS -> new PrintTaskLookupResult(
                    true,
                    "OK",
                    "打印任务已成功完成",
                    scenario,
                    new PrintTaskInfo(
                            taskId,
                            orderId,
                            PrintTaskStatus.SUCCEEDED,
                            "前台打印机",
                            null,
                            0
                    )
            );
            case COMPLETE_FAILED -> new PrintTaskLookupResult(
                    true,
                    "PRINT_FAILED",
                    "打印任务执行失败",
                    scenario,
                    new PrintTaskInfo(
                            taskId,
                            orderId,
                            PrintTaskStatus.FAILED,
                            "厨房打印机",
                            "打印机离线",
                            3
                    )
            );
            case PENDING -> new PrintTaskLookupResult(
                    true,
                    "PRINT_PENDING",
                    "打印任务仍在等待执行",
                    scenario,
                    new PrintTaskInfo(
                            taskId,
                            orderId,
                            PrintTaskStatus.PENDING,
                            "厨房打印机",
                            null,
                            1
                    )
            );
            case INCOMPLETE -> new PrintTaskLookupResult(
                    true,
                    "INCOMPLETE_DATA",
                    "打印任务存在，但部分诊断字段缺失",
                    scenario,
                    new PrintTaskInfo(
                            taskId,
                            orderId,
                            null,
                            null,
                            null,
                            null
                    )
            );
            case NOT_FOUND -> new PrintTaskLookupResult(
                    false,
                    "PRINT_TASK_NOT_FOUND",
                    "未找到该订单的打印任务",
                    scenario,
                    null
            );
            case RANDOM -> throw new IllegalStateException("RANDOM 场景必须先解析为具体场景");
        };
    }

    private PrintSimulationScenario resolveScenario(PrintSimulationScenario requestedScenario) {
        if (requestedScenario != null && requestedScenario != PrintSimulationScenario.RANDOM) {
            return requestedScenario;
        }
        int index = ThreadLocalRandom.current().nextInt(RANDOM_SCENARIOS.size());
        return RANDOM_SCENARIOS.get(index);
    }
}
