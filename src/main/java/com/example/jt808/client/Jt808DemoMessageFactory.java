package com.example.jt808.client;

import com.example.jt808.common.ByteUtils;
import com.example.jt808.common.Jt808Constants;
import com.example.jt808.model.Jt808Message;
import com.example.jt808.model.TerminalCommonReply;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Jt808DemoMessageFactory {
    private Jt808DemoMessageFactory() {
    }

    public static Jt808Message build0100(String phone, int flowId) {
        ByteBuf body = Unpooled.buffer();
        body.writeShort(31);
        body.writeShort(1);
        body.writeBytes(ByteUtils.fixedLengthBytes("ABCDE", 5, ByteUtils.GBK));
        body.writeBytes(ByteUtils.fixedLengthBytes("NETTY-JT808-MODEL", 20, ByteUtils.GBK));
        body.writeBytes(ByteUtils.fixedLengthBytes("T000001", 7, ByteUtils.GBK));
        body.writeByte(1);
        body.writeBytes("A12345".getBytes(ByteUtils.GBK));

        byte[] bytes = new byte[body.readableBytes()];
        body.readBytes(bytes);

        Jt808Message msg = new Jt808Message();
        msg.setMessageId(Jt808Constants.MSG_TERMINAL_REGISTER);
        msg.setTerminalPhone(phone);
        msg.setFlowId(flowId);
        msg.setBodyProps(bytes.length & 0x03FF);
        msg.setBody(bytes);
        return msg;
    }

    public static Jt808Message build0102(String phone, int flowId, String authCode) {
        byte[] body = ByteUtils.ascii(authCode);
        Jt808Message msg = new Jt808Message();
        msg.setMessageId(Jt808Constants.MSG_TERMINAL_AUTH);
        msg.setTerminalPhone(phone);
        msg.setFlowId(flowId);
        msg.setBodyProps(body.length & 0x03FF);
        msg.setBody(body);
        return msg;
    }

    public static Jt808Message build0200(String phone, int flowId, double lat, double lon) {
        ByteBuf body = Unpooled.buffer();
        body.writeInt(0);
        body.writeInt(2);
        body.writeInt((int) Math.round(lat * 1_000_000));
        body.writeInt((int) Math.round(lon * 1_000_000));
        body.writeShort(15);
        body.writeShort(680);
        body.writeShort(90);

        String yyMMddHHmmss = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        body.writeBytes(ByteUtils.bcdToStringBytes(yyMMddHHmmss, 6));

        byte[] bytes = new byte[body.readableBytes()];
        body.readBytes(bytes);

        Jt808Message msg = new Jt808Message();
        msg.setMessageId(Jt808Constants.MSG_LOCATION_REPORT);
        msg.setTerminalPhone(phone);
        msg.setFlowId(flowId);
        msg.setBodyProps(bytes.length & 0x03FF);
        msg.setBody(bytes);
        return msg;
    }

    public static Jt808Message build0001(String phone, int flowId, int replyFlowId, int replyMsgId, int result) {
        ByteBuf body = Unpooled.buffer(5);
        body.writeShort(replyFlowId);
        body.writeShort(replyMsgId);
        body.writeByte(result);
        byte[] bytes = new byte[body.readableBytes()];
        body.readBytes(bytes);

        Jt808Message msg = new Jt808Message();
        msg.setMessageId(Jt808Constants.MSG_TERMINAL_COMMON_REPLY);
        msg.setTerminalPhone(phone);
        msg.setFlowId(flowId);
        msg.setBodyProps(bytes.length & 0x03FF);
        msg.setBody(bytes);
        return msg;
    }

    public static int decodeReplyResult(Jt808Message reply) {
        if (reply.getMessageId() == Jt808Constants.MSG_PLATFORM_REGISTER_REPLY) {
            return reply.getBody()[2] & 0xFF;
        }
        if (reply.getMessageId() == Jt808Constants.MSG_PLATFORM_COMMON_REPLY) {
            return reply.getBody()[4] & 0xFF;
        }
        return 0xFF;
    }

    public static String decodeAuthCodeFrom8100(Jt808Message reply) {
        if (reply.getMessageId() != Jt808Constants.MSG_PLATFORM_REGISTER_REPLY) {
            return "";
        }
        byte[] body = reply.getBody();
        if (body.length <= 3) {
            return "";
        }
        byte[] auth = new byte[body.length - 3];
        System.arraycopy(body, 3, auth, 0, auth.length);
        return new String(auth, StandardCharsets.US_ASCII);
    }

    public static boolean isAckFor(Jt808Message reply, int msgId) {
        if (reply.getMessageId() != Jt808Constants.MSG_PLATFORM_COMMON_REPLY) {
            return false;
        }
        ByteBuf buf = Unpooled.wrappedBuffer(reply.getBody());
        buf.readUnsignedShort();
        int replyMsgId = buf.readUnsignedShort();
        return replyMsgId == msgId;
    }

    public static TerminalCommonReply decode0001Body(Jt808Message reply) {
        if (reply.getMessageId() != Jt808Constants.MSG_PLATFORM_COMMON_REPLY) {
            return null;
        }
        ByteBuf buf = Unpooled.wrappedBuffer(reply.getBody());
        int replyFlow = buf.readUnsignedShort();
        int replyMsgId = buf.readUnsignedShort();
        int result = buf.readUnsignedByte();
        return new TerminalCommonReply(replyFlow, replyMsgId, result);
    }
}
