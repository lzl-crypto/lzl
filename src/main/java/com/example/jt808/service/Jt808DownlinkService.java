package com.example.jt808.service;

import com.example.jt808.common.Jt808BodyCodec;
import com.example.jt808.model.Jt808Message;
import com.example.jt808.server.PendingCommand;
import com.example.jt808.server.TerminalSession;
import com.example.jt808.service.dto.DownlinkResult;
import io.netty.channel.Channel;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class Jt808DownlinkService {
    private final TerminalSessionRegistry sessionRegistry;

    public Jt808DownlinkService(TerminalSessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public DownlinkResult send(String terminalPhone, int messageId, byte[] body, long timeoutMs) {
        TerminalSession session = sessionRegistry.findByPhone(terminalPhone).orElse(null);
        if (session == null) {
            return new DownlinkResult(terminalPhone, messageId, -1, null, "OFFLINE", "terminal not connected");
        }
        if (!session.isAuthenticated()) {
            return new DownlinkResult(terminalPhone, messageId, -1, null, "UNAUTH", "terminal not authenticated");
        }
        Channel channel = session.getChannel();
        if (channel == null || !channel.isActive()) {
            return new DownlinkResult(terminalPhone, messageId, -1, null, "OFFLINE", "terminal channel inactive");
        }

        int flowId = session.nextPlatformFlow();
        PendingCommand pending = new PendingCommand(flowId, messageId);
        session.getPendingCommands().put(flowId, pending);

        Jt808Message downlink = Jt808BodyCodec.buildPlatformMessage(terminalPhone, flowId, messageId, body);
        channel.writeAndFlush(downlink);

        try {
            Integer terminalResult = pending.getFuture().get(timeoutMs, TimeUnit.MILLISECONDS);
            return new DownlinkResult(terminalPhone, messageId, flowId, terminalResult, "ACK", "terminal replied");
        } catch (TimeoutException e) {
            return new DownlinkResult(terminalPhone, messageId, flowId, null, "TIMEOUT", "terminal reply timeout");
        } catch (Exception e) {
            return new DownlinkResult(terminalPhone, messageId, flowId, null, "ERROR", e.getMessage());
        } finally {
            session.getPendingCommands().remove(flowId);
        }
    }
}
