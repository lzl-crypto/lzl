package com.example.jt808.server;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

public class PendingCommand {
    private final int flowId;
    private final int messageId;
    private final Instant sentAt;
    private final CompletableFuture<Integer> future;

    public PendingCommand(int flowId, int messageId) {
        this.flowId = flowId;
        this.messageId = messageId;
        this.sentAt = Instant.now();
        this.future = new CompletableFuture<>();
    }

    public int getFlowId() {
        return flowId;
    }

    public int getMessageId() {
        return messageId;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public CompletableFuture<Integer> getFuture() {
        return future;
    }
}
