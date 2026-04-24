package com.example.jt808.server;

import io.netty.util.AttributeKey;

public final class SessionKeys {
    private SessionKeys() {
    }

    public static final AttributeKey<TerminalSession> SESSION = AttributeKey.valueOf("JT808_SESSION");
}
