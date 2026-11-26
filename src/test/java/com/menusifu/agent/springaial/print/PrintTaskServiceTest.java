package com.menusifu.agent.springaial.print;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PrintTaskServiceTest {

    private final PrintTaskService service = new PrintTaskService();

    @Test
    void shouldReturnCompleteFailureScenario() {
        PrintTaskLookupResult result = service.queryPrintTask(
                10001L,
                80002L,
                PrintSimulationScenario.COMPLETE_FAILED
        );

        assertThat(result.found()).isTrue();
        assertThat(result.scenario()).isEqualTo(PrintSimulationScenario.COMPLETE_FAILED);
        assertThat(result.task().status()).isEqualTo(PrintTaskStatus.FAILED);
        assertThat(result.task().failureReason()).isEqualTo("打印机离线");
        assertThat(result.task().retryCount()).isEqualTo(3);
    }

    @Test
    void shouldReturnIncompleteDataScenario() {
        PrintTaskLookupResult result = service.queryPrintTask(
                10001L,
                80002L,
                PrintSimulationScenario.INCOMPLETE
        );

        assertThat(result.found()).isTrue();
        assertThat(result.code()).isEqualTo("INCOMPLETE_DATA");
        assertThat(result.task().status()).isNull();
        assertThat(result.task().printerName()).isNull();
        assertThat(result.task().failureReason()).isNull();
    }

    @Test
    void shouldResolveRandomToConcreteScenario() {
        PrintTaskLookupResult result = service.queryPrintTask(
                10001L,
                80002L,
                PrintSimulationScenario.RANDOM
        );

        assertThat(result.scenario()).isNotEqualTo(PrintSimulationScenario.RANDOM);
    }
}
