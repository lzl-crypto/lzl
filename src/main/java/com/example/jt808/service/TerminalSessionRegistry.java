package com.example.jt808.service;

import com.example.jt808.server.TerminalSession;
import io.netty.channel.Channel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TerminalSessionRegistry {
    private final Map<String, TerminalSession> byPhone = new ConcurrentHashMap<>();
    private final Map<String, String> phoneByChannelId = new ConcurrentHashMap<>();

    public TerminalSession register(String phone, Channel channel) {
        TerminalSession session = byPhone.compute(phone, (k, old) -> {
            if (old == null) {
                return new TerminalSession(phone, channel);
            }
            old.setChannel(channel);
            old.touch();
            return old;
        });
        String normalized = normalizePhone(phone);
        if (!normalized.equals(phone)) {
            byPhone.put(normalized, session);
        }
        phoneByChannelId.put(channel.id().asLongText(), phone);
        return session;
    }

    public Optional<TerminalSession> findByPhone(String phone) {
        TerminalSession session = byPhone.get(phone);
        if (session != null) {
            return Optional.of(session);
        }
        return Optional.ofNullable(byPhone.get(normalizePhone(phone)));
    }

    public Optional<TerminalSession> findByChannel(Channel channel) {
        String phone = phoneByChannelId.get(channel.id().asLongText());
        if (phone == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byPhone.get(phone));
    }

    public void removeByChannel(Channel channel) {
        String phone = phoneByChannelId.remove(channel.id().asLongText());
        if (phone != null) {
            String normalized = normalizePhone(phone);
            TerminalSession session = byPhone.get(phone);
            if (session != null && session.getChannel() != null && session.getChannel().id().equals(channel.id())) {
                byPhone.remove(phone);
                byPhone.remove(normalized);
            }
        }
    }

    public List<TerminalSession> allSessions() {
        return new ArrayList<>(new LinkedHashSet<>(byPhone.values()));
    }

    private static String normalizePhone(String phone) {
        if (phone == null) {
            return "";
        }
        String normalized = phone.replaceAll("^0+", "");
        return normalized.isEmpty() ? "0" : normalized;
    }
}
