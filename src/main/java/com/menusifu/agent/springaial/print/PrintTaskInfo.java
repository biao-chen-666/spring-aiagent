package com.menusifu.agent.springaial.print;

public record PrintTaskInfo(
        Long taskId,
        Long orderId,
        PrintTaskStatus status,
        String printerName,
        String failureReason,
        Integer retryCount
) {
}
