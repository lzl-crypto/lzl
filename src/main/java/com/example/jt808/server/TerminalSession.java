package com.example.jt808.server;

import io.netty.channel.Channel;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class TerminalSession {
    private final String terminalPhone;
    private final AtomicInteger platformFlow = new AtomicInteger(1);
    private final Map<Integer, PendingCommand> pendingCommands = new ConcurrentHashMap<>();

    private volatile boolean authenticated;
    private volatile Instant lastActiveAt;
    private volatile Channel channel;

    public TerminalSession(String terminalPhone, Channel channel) {
        this.terminalPhone = terminalPhone;
        this.channel = channel;
        this.lastActiveAt = Instant.now();
    }

    public String getTerminalPhone() {
        return terminalPhone;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public void setAuthenticated(boolean authenticated) {
        this.authenticated = authenticated;
    }

    public Instant getLastActiveAt() {
        return lastActiveAt;
    }

    public void touch() {
        this.lastActiveAt = Instant.now();
    }

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }

    public int nextPlatformFlow() {
        return platformFlow.getAndIncrement() & 0xFFFF;
    }

    public Map<Integer, PendingCommand> getPendingCommands() {
        return pendingCommands;
    }
}
