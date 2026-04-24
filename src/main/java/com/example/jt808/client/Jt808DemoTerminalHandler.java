package com.example.jt808.client;

import com.example.jt808.common.Jt808Constants;
import com.example.jt808.model.Jt808Message;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.util.concurrent.ScheduledFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Jt808DemoTerminalHandler extends SimpleChannelInboundHandler<Jt808Message> {
    private static final Logger log = LoggerFactory.getLogger(Jt808DemoTerminalHandler.class);

    private final String phone;
    private final AtomicInteger flow = new AtomicInteger(1);
    private volatile String authCode = Jt808Constants.DEFAULT_AUTH_CODE;
    private volatile int reportIntervalSeconds = 5;
    private ScheduledFuture<?> reportFuture;

    public Jt808DemoTerminalHandler(String phone) {
        this.phone = phone;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("demo terminal connected, send 0100 register");
        ctx.writeAndFlush(Jt808DemoMessageFactory.build0100(phone, nextFlow()));
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Jt808Message msg) {
        int msgId = msg.getMessageId();
        if (msgId == Jt808Constants.MSG_PLATFORM_REGISTER_REPLY) {
            int result = Jt808DemoMessageFactory.decodeReplyResult(msg);
            log.info("receive 8100 register reply result={}", result);
            if (result == Jt808Constants.RESULT_SUCCESS) {
                String code = Jt808DemoMessageFactory.decodeAuthCodeFrom8100(msg);
                if (!code.isBlank()) {
                    authCode = code;
                }
                ctx.writeAndFlush(Jt808DemoMessageFactory.build0102(phone, nextFlow(), authCode));
            }
            return;
        }

        if (msgId == Jt808Constants.MSG_PLATFORM_COMMON_REPLY) {
            int result = Jt808DemoMessageFactory.decodeReplyResult(msg);
            if (Jt808DemoMessageFactory.isAckFor(msg, Jt808Constants.MSG_TERMINAL_AUTH)) {
                log.info("receive 8001 auth ack result={}", result);
                if (result == Jt808Constants.RESULT_SUCCESS) {
                    startLocationReport(ctx.channel());
                }
                return;
            }

            if (Jt808DemoMessageFactory.isAckFor(msg, Jt808Constants.MSG_LOCATION_REPORT)) {
                log.info("receive 8001 location ack result={}", result);
            }
            return;
        }

        if (msgId == Jt808Constants.MSG_TEXT_MESSAGE_ISSUE ||
                msgId == Jt808Constants.MSG_TEMP_TRACK_CONTROL ||
                msgId == Jt808Constants.MSG_SET_TERMINAL_PARAMS) {
            handleDownlinkCommand(ctx, msg);
        }
    }

    private void handleDownlinkCommand(ChannelHandlerContext ctx, Jt808Message msg) {
        int result = Jt808Constants.RESULT_SUCCESS;
        if (msg.getMessageId() == Jt808Constants.MSG_TEMP_TRACK_CONTROL && msg.getBody() != null && msg.getBody().length >= 4) {
            int interval = ((msg.getBody()[0] & 0xFF) << 8) | (msg.getBody()[1] & 0xFF);
            if (interval > 0) {
                reportIntervalSeconds = interval;
                restartReportTask(ctx.channel());
            }
        }
        log.info("receive downlink command msgId=0x{} flow={} bodyLen={}",
                Integer.toHexString(msg.getMessageId()),
                msg.getFlowId(),
                msg.getBody() == null ? 0 : msg.getBody().length);

        ctx.writeAndFlush(Jt808DemoMessageFactory.build0001(phone, nextFlow(), msg.getFlowId(), msg.getMessageId(), result));
    }

    private void startLocationReport(Channel channel) {
        if (reportFuture != null && !reportFuture.isCancelled()) {
            return;
        }
        scheduleReport(channel);
    }

    private void restartReportTask(Channel channel) {
        if (reportFuture != null) {
            reportFuture.cancel(false);
        }
        scheduleReport(channel);
    }

    private void scheduleReport(Channel channel) {
        log.info("start periodic 0200 location report interval={}s", reportIntervalSeconds);
        reportFuture = channel.eventLoop().scheduleAtFixedRate(() -> {
            if (!channel.isActive()) {
                return;
            }
            Jt808Message report = Jt808DemoMessageFactory.build0200(phone, nextFlow(), 31.2304, 121.4737);
            channel.writeAndFlush(report);
        }, 0, reportIntervalSeconds, TimeUnit.SECONDS);
    }

    private int nextFlow() {
        return flow.getAndIncrement() & 0xFFFF;
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        if (reportFuture != null) {
            reportFuture.cancel(false);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("demo terminal error", cause);
        ctx.close();
    }
}
