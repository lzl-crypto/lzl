package com.example.jt808.server;

import com.example.jt808.common.Jt808BodyCodec;
import com.example.jt808.common.Jt808Constants;
import com.example.jt808.config.Jt808GatewayProperties;
import com.example.jt808.model.Jt808Message;
import com.example.jt808.model.LocationReport;
import com.example.jt808.model.TerminalCommonReply;
import com.example.jt808.model.TerminalRegister;
import com.example.jt808.service.TerminalSessionRegistry;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@ChannelHandler.Sharable
public class Jt808ServerHandler extends SimpleChannelInboundHandler<Jt808Message> {
    private static final Logger log = LoggerFactory.getLogger(Jt808ServerHandler.class);

    private final TerminalSessionRegistry sessionRegistry;
    private final Jt808GatewayProperties properties;

    public Jt808ServerHandler(TerminalSessionRegistry sessionRegistry, Jt808GatewayProperties properties) {
        this.sessionRegistry = sessionRegistry;
        this.properties = properties;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("terminal channel active: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        sessionRegistry.removeByChannel(ctx.channel());
        log.info("terminal channel inactive: {}", ctx.channel().remoteAddress());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Jt808Message msg) {
        switch (msg.getMessageId()) {
            case Jt808Constants.MSG_TERMINAL_REGISTER -> handle0100(ctx, msg);
            case Jt808Constants.MSG_TERMINAL_AUTH -> handle0102(ctx, msg);
            case Jt808Constants.MSG_LOCATION_REPORT -> handle0200(ctx, msg);
            case Jt808Constants.MSG_TERMINAL_COMMON_REPLY -> handle0001(ctx, msg);
            case Jt808Constants.MSG_TERMINAL_HEARTBEAT -> handle0002(ctx, msg);
            default -> {
                log.warn("unsupported msgId=0x{} terminal={}", Integer.toHexString(msg.getMessageId()), msg.getTerminalPhone());
                send8001(ctx, msg, Jt808Constants.RESULT_NOT_SUPPORT);
            }
        }
    }

    private void handle0100(ChannelHandlerContext ctx, Jt808Message msg) {
        TerminalRegister register = Jt808BodyCodec.decode0100(msg.getBody());
        TerminalSession session = sessionRegistry.register(msg.getTerminalPhone(), ctx.channel());
        session.setAuthenticated(false);
        session.touch();

        log.info("0100 register terminal={} province={} city={} manufacturer={} model={} terminalId={} plateNo= {}",
                msg.getTerminalPhone(),
                register.provinceId(),
                register.cityId(),
                register.manufacturerId(),
                register.terminalModel(),
                register.terminalId(),
                register.plateNo());

        byte[] body = Jt808BodyCodec.encode8100Body(msg.getFlowId(), Jt808Constants.RESULT_SUCCESS, properties.getAuthCode());
        Jt808Message reply = Jt808BodyCodec.buildPlatformMessage(
                msg.getTerminalPhone(),
                session.nextPlatformFlow(),
                Jt808Constants.MSG_PLATFORM_REGISTER_REPLY,
                body
        );
        ctx.writeAndFlush(reply);
    }

    private void handle0102(ChannelHandlerContext ctx, Jt808Message msg) {
        TerminalSession session = sessionRegistry.findByPhone(msg.getTerminalPhone()).orElse(null);
        String authCode = Jt808BodyCodec.decode0102(msg.getBody());

        byte result = Jt808Constants.RESULT_FAIL;
        if (session != null && properties.getAuthCode().equals(authCode)) {
            session.setAuthenticated(true);
            session.touch();
            result = Jt808Constants.RESULT_SUCCESS;
        }
        log.info("0102 auth terminal={} authCode={} result={}", msg.getTerminalPhone(), authCode, result);
        send8001(ctx, msg, result);
    }

    private void handle0200(ChannelHandlerContext ctx, Jt808Message msg) {
        TerminalSession session = sessionRegistry.findByPhone(msg.getTerminalPhone()).orElse(null);
        if (session == null || !session.isAuthenticated()) {
            log.warn("0200 rejected, terminal not authenticated: {}", msg.getTerminalPhone());
            send8001(ctx, msg, Jt808Constants.RESULT_FAIL);
            return;
        }

        session.touch();
        LocationReport report = Jt808BodyCodec.decode0200(msg.getBody());
        log.info("0200 location terminal={} lat={} lon={} speed={}km/h dir={} time={} alarm=0x{} status=0x{}",
                msg.getTerminalPhone(),
                report.latitude(),
                report.longitude(),
                report.speed(),
                report.direction(),
                report.timeBcd(),
                Long.toHexString(report.alarmFlag()),
                Long.toHexString(report.status()));

        send8001(ctx, msg, Jt808Constants.RESULT_SUCCESS);
    }

    private void handle0001(ChannelHandlerContext ctx, Jt808Message msg) {
        TerminalSession session = sessionRegistry.findByPhone(msg.getTerminalPhone()).orElse(null);
        if (session == null) {
            log.warn("0001 ignored, session not found terminal={}", msg.getTerminalPhone());
            return;
        }
        session.touch();
        TerminalCommonReply commonReply = Jt808BodyCodec.decode0001(msg.getBody());
        PendingCommand pending = session.getPendingCommands().get(commonReply.replyFlowId());
        if (pending != null && pending.getMessageId() == commonReply.replyMsgId()) {
            pending.getFuture().complete(commonReply.result());
            log.info("0001 ack terminal={} flow={} msgId=0x{} result={}",
                    msg.getTerminalPhone(),
                    commonReply.replyFlowId(),
                    Integer.toHexString(commonReply.replyMsgId()),
                    commonReply.result());
            return;
        }
        log.warn("0001 unmatched ack terminal={} flow={} msgId=0x{}",
                msg.getTerminalPhone(),
                commonReply.replyFlowId(),
                Integer.toHexString(commonReply.replyMsgId()));
    }

    private void handle0002(ChannelHandlerContext ctx, Jt808Message msg) {
        TerminalSession session = sessionRegistry.findByPhone(msg.getTerminalPhone()).orElse(null);
        if (session != null) {
            session.touch();
        }
        send8001(ctx, msg, Jt808Constants.RESULT_SUCCESS);
    }

    private void send8001(ChannelHandlerContext ctx, Jt808Message req, int result) {
        TerminalSession session = sessionRegistry.findByPhone(req.getTerminalPhone()).orElse(null);
        int flowId = session == null ? req.getFlowId() : session.nextPlatformFlow();
        byte[] body = Jt808BodyCodec.encode8001Body(req.getFlowId(), req.getMessageId(), result);
        Jt808Message reply = Jt808BodyCodec.buildPlatformMessage(
                req.getTerminalPhone(),
                flowId,
                Jt808Constants.MSG_PLATFORM_COMMON_REPLY,
                body
        );
        ctx.writeAndFlush(reply);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("terminal channel error: {}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }
}
