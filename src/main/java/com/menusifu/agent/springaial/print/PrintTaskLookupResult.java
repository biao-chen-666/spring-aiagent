package com.menusifu.agent.springaial.print;

public record PrintTaskLookupResult(
        boolean found,
        String code,
        String message,
        PrintSimulationScenario scenario,
        PrintTaskInfo task
) {
}
