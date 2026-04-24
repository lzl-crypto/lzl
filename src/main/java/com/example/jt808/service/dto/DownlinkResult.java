package com.example.jt808.service.dto;

public record DownlinkResult(
        String terminalPhone,
        int messageId,
        int platformFlowId,
        Integer terminalResult,
        String status,
        String message
) {
}
