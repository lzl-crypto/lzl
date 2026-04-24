package com.example.jt808.common;

import com.example.jt808.model.Jt808Message;
import com.example.jt808.model.LocationReport;
import com.example.jt808.model.TerminalCommonReply;
import com.example.jt808.model.TerminalParamItem;
import com.example.jt808.model.TerminalRegister;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.charset.StandardCharsets;
import java.util.List;

public final class Jt808BodyCodec {
    private Jt808BodyCodec() {
    }

    public static TerminalRegister decode0100(byte[] body) {
        ByteBuf buf = Unpooled.wrappedBuffer(body);
        int province = buf.readUnsignedShort();
        int city = buf.readUnsignedShort();

        byte[] manufacturer = new byte[5];
        buf.readBytes(manufacturer);
        byte[] model = new byte[20];
        buf.readBytes(model);
        byte[] terminalId = new byte[7];
        buf.readBytes(terminalId);

        int plateColor = buf.readUnsignedByte();
        byte[] plateNo = new byte[buf.readableBytes()];
        buf.readBytes(plateNo);

        return new TerminalRegister(
                province,
                city,
                ByteUtils.trimZeroString(manufacturer, StandardCharsets.US_ASCII),
                ByteUtils.trimZeroString(model, StandardCharsets.US_ASCII),
                ByteUtils.trimZeroString(terminalId, StandardCharsets.US_ASCII),
                plateColor,
                ByteUtils.trimZeroString(plateNo, ByteUtils.GBK)
        );
    }

    public static String decode0102(byte[] body) {
        return new String(body, StandardCharsets.US_ASCII);
    }

    public static LocationReport decode0200(byte[] body) {
        if (body.length < 28) {
            throw new IllegalArgumentException("0200 body length < 28");
        }
        ByteBuf buf = Unpooled.wrappedBuffer(body);
        long alarm = buf.readUnsignedInt();
        long status = buf.readUnsignedInt();
        double lat = buf.readUnsignedInt() / 1_000_000d;
        double lon = buf.readUnsignedInt() / 1_000_000d;
        int alt = buf.readUnsignedShort();
        double speed = buf.readUnsignedShort() / 10d;
        int direction = buf.readUnsignedShort();

        byte[] time = new byte[6];
        buf.readBytes(time);

        return new LocationReport(alarm, status, lat, lon, alt, speed, direction, ByteUtils.bcdToString(time));
    }

    public static TerminalCommonReply decode0001(byte[] body) {
        if (body == null || body.length < 5) {
            throw new IllegalArgumentException("0001 body length < 5");
        }
        ByteBuf buf = Unpooled.wrappedBuffer(body);
        int replyFlowId = buf.readUnsignedShort();
        int replyMsgId = buf.readUnsignedShort();
        int result = buf.readUnsignedByte();
        return new TerminalCommonReply(replyFlowId, replyMsgId, result);
    }

    public static byte[] encode8001Body(int replyFlowId, int replyMsgId, int result) {
        ByteBuf buf = Unpooled.buffer(5);
        buf.writeShort(replyFlowId);
        buf.writeShort(replyMsgId);
        buf.writeByte(result);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public static byte[] encode8100Body(int replyFlowId, int result, String authCode) {
        byte[] auth = authCode == null ? new byte[0] : authCode.getBytes(StandardCharsets.US_ASCII);
        ByteBuf buf = Unpooled.buffer(3 + auth.length);
        buf.writeShort(replyFlowId);
        buf.writeByte(result);
        buf.writeBytes(auth);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public static byte[] encode8103Body(List<TerminalParamItem> items) {
        if (items == null || items.isEmpty()) {
            return new byte[]{0};
        }
        ByteBuf buf = Unpooled.buffer();
        buf.writeByte(items.size());
        for (TerminalParamItem item : items) {
            byte[] value = item.value() == null ? new byte[0] : item.value();
            if (value.length > 0xFF) {
                throw new IllegalArgumentException("8103 param value length > 255, id=" + item.id());
            }
            buf.writeInt((int) item.id());
            buf.writeByte(value.length);
            buf.writeBytes(value);
        }
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public static byte[] encode8202Body(int intervalSeconds, int validSeconds) {
        ByteBuf buf = Unpooled.buffer(4);
        buf.writeShort(intervalSeconds);
        buf.writeShort(validSeconds);
        byte[] out = new byte[4];
        buf.readBytes(out);
        return out;
    }

    public static byte[] encode8300Body(int flag, String text) {
        byte[] textBytes = text == null ? new byte[0] : text.getBytes(ByteUtils.GBK);
        ByteBuf buf = Unpooled.buffer(1 + textBytes.length);
        buf.writeByte(flag & 0xFF);
        buf.writeBytes(textBytes);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public static Jt808Message buildPlatformMessage(String terminalPhone, int flowId, int messageId, byte[] body) {
        Jt808Message message = new Jt808Message();
        message.setTerminalPhone(terminalPhone);
        message.setFlowId(flowId);
        message.setMessageId(messageId);
        message.setBodyProps(body.length & 0x03FF);
        message.setBody(body);
        return message;
    }
}
