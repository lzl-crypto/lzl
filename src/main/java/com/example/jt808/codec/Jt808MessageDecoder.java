package com.example.jt808.codec;

import com.example.jt808.common.ByteUtils;
import com.example.jt808.model.Jt808Message;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.CorruptedFrameException;

import java.util.ArrayList;
import java.util.List;

public class Jt808MessageDecoder extends ByteToMessageDecoder {

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        while (true) {
            int start = indexOf(in, in.readerIndex(), in.writerIndex(), (byte) 0x7E);
            if (start < 0) {
                in.skipBytes(in.readableBytes());
                return;
            }
            int end = indexOf(in, start + 1, in.writerIndex(), (byte) 0x7E);
            if (end < 0) {
                in.readerIndex(start);
                return;
            }

            int frameLen = end - start - 1;
            in.readerIndex(start + 1);
            if (frameLen <= 0) {
                in.readerIndex(end + 1);
                continue;
            }

            byte[] frame = new byte[frameLen];
            in.readBytes(frame);
            in.readerIndex(end + 1);

            byte[] unescaped = unescape(frame);
            if (unescaped.length < 13) {
                continue;
            }

            byte checkCode = unescaped[unescaped.length - 1];
            byte[] content = new byte[unescaped.length - 1];
            System.arraycopy(unescaped, 0, content, 0, content.length);
            if (ByteUtils.xor(content) != checkCode) {
                throw new CorruptedFrameException("JT808 checksum mismatch");
            }

            ByteBuf payload = ctx.alloc().buffer(content.length);
            try {
                payload.writeBytes(content);
                Jt808Message msg = new Jt808Message();
                msg.setMessageId(payload.readUnsignedShort());
                int bodyProps = payload.readUnsignedShort();
                msg.setBodyProps(bodyProps);

                byte[] phoneBcd = new byte[6];
                payload.readBytes(phoneBcd);
                msg.setTerminalPhone(ByteUtils.bcdToString(phoneBcd));

                msg.setFlowId(payload.readUnsignedShort());
                if ((bodyProps & 0x2000) != 0) {
                    msg.setTotalPackage(payload.readUnsignedShort());
                    msg.setPackageSeq(payload.readUnsignedShort());
                }

                int bodyLen = bodyProps & 0x03FF;
                if (bodyLen > payload.readableBytes()) {
                    throw new CorruptedFrameException("JT808 body length invalid");
                }
                byte[] body = new byte[bodyLen];
                payload.readBytes(body);
                msg.setBody(body);
                out.add(msg);
            } finally {
                payload.release();
            }
        }
    }

    private static int indexOf(ByteBuf in, int from, int to, byte value) {
        for (int i = from; i < to; i++) {
            if (in.getByte(i) == value) {
                return i;
            }
        }
        return -1;
    }

    private static byte[] unescape(byte[] src) {
        List<Byte> result = new ArrayList<>(src.length);
        for (int i = 0; i < src.length; i++) {
            int b = src[i] & 0xFF;
            if (b == 0x7D && i + 1 < src.length) {
                int next = src[++i] & 0xFF;
                if (next == 0x01) {
                    result.add((byte) 0x7D);
                } else if (next == 0x02) {
                    result.add((byte) 0x7E);
                } else {
                    result.add((byte) b);
                    result.add((byte) next);
                }
            } else {
                result.add((byte) b);
            }
        }
        byte[] out = new byte[result.size()];
        for (int i = 0; i < result.size(); i++) {
            out[i] = result.get(i);
        }
        return out;
    }
}
