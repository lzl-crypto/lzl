package com.example.jt808.common;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public final class ByteUtils {
    private ByteUtils() {
    }

    public static final Charset GBK = Charset.forName("GBK");

    public static byte xor(byte[] data) {
        byte value = 0;
        for (byte b : data) {
            value ^= b;
        }
        return value;
    }

    public static byte[] bcdToStringBytes(String digits, int byteLen) {
        String normalized = digits == null ? "" : digits;
        if (normalized.length() > byteLen * 2) {
            normalized = normalized.substring(normalized.length() - byteLen * 2);
        }
        if (normalized.length() < byteLen * 2) {
            normalized = "0".repeat(byteLen * 2 - normalized.length()) + normalized;
        }
        byte[] out = new byte[byteLen];
        for (int i = 0; i < byteLen; i++) {
            int hi = Character.digit(normalized.charAt(i * 2), 16);
            int lo = Character.digit(normalized.charAt(i * 2 + 1), 16);
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    public static String bcdToString(byte[] bcd) {
        StringBuilder sb = new StringBuilder(bcd.length * 2);
        for (byte b : bcd) {
            sb.append((b >> 4) & 0x0F).append(b & 0x0F);
        }
        return sb.toString();
    }

    public static String trimZeroString(byte[] bytes, Charset charset) {
        int len = bytes.length;
        while (len > 0 && bytes[len - 1] == 0) {
            len--;
        }
        return new String(bytes, 0, len, charset);
    }

    public static byte[] fixedLengthBytes(String text, int size, Charset charset) {
        byte[] target = new byte[size];
        byte[] raw = text == null ? new byte[0] : text.getBytes(charset);
        System.arraycopy(raw, 0, target, 0, Math.min(raw.length, target.length));
        return target;
    }

    public static byte[] ascii(String text) {
        return text == null ? new byte[0] : text.getBytes(StandardCharsets.US_ASCII);
    }
}
