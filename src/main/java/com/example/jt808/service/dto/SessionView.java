package com.example.jt808.service.dto;

import java.time.Instant;

public record SessionView(
        String terminalPhone,
        boolean authenticated,
        String remoteAddress,
        Instant lastActiveAt,
        int pendingCommandCount
) {
}
