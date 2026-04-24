package com.example.jt808.codec;

import com.example.jt808.common.ByteUtils;
import com.example.jt808.model.Jt808Message;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

public class Jt808MessageEncoder extends MessageToByteEncoder<Jt808Message> {

    @Override
    protected void encode(ChannelHandlerContext ctx, Jt808Message msg, ByteBuf out) {
        ByteBuf payload = ctx.alloc().buffer();
        try {
            byte[] body = msg.getBody() == null ? new byte[0] : msg.getBody();
            int bodyProps = msg.getBodyProps();
            bodyProps = (bodyProps & 0xFC00) | (body.length & 0x03FF);

            payload.writeShort(msg.getMessageId());
            payload.writeShort(bodyProps);
            payload.writeBytes(ByteUtils.bcdToStringBytes(msg.getTerminalPhone(), 6));
            payload.writeShort(msg.getFlowId());
            if ((bodyProps & 0x2000) != 0) {
                payload.writeShort(msg.getTotalPackage());
                payload.writeShort(msg.getPackageSeq());
            }
            payload.writeBytes(body);

            byte[] data = new byte[payload.readableBytes()];
            payload.getBytes(0, data);
            byte checkCode = ByteUtils.xor(data);

            ByteBuf escaped = ctx.alloc().buffer(data.length + 8);
            try {
                escapeAndWrite(data, escaped);
                escapeAndWrite(new byte[]{checkCode}, escaped);

                out.writeByte(0x7E);
                out.writeBytes(escaped);
                out.writeByte(0x7E);
            } finally {
                escaped.release();
            }
        } finally {
            payload.release();
        }
    }

    private static void escapeAndWrite(byte[] src, ByteBuf out) {
        for (byte b : src) {
            int ub = b & 0xFF;
            if (ub == 0x7E) {
                out.writeByte(0x7D).writeByte(0x02);
            } else if (ub == 0x7D) {
                out.writeByte(0x7D).writeByte(0x01);
            } else {
                out.writeByte(ub);
            }
        }
    }
}
