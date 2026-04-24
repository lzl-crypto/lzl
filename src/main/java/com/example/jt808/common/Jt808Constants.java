package com.example.jt808.common;

public final class Jt808Constants {
    private Jt808Constants() {
    }

    public static final int MSG_TERMINAL_COMMON_REPLY = 0x0001;
    public static final int MSG_TERMINAL_HEARTBEAT = 0x0002;
    public static final int MSG_TERMINAL_REGISTER = 0x0100;
    public static final int MSG_TERMINAL_AUTH = 0x0102;
    public static final int MSG_LOCATION_REPORT = 0x0200;

    public static final int MSG_PLATFORM_COMMON_REPLY = 0x8001;
    public static final int MSG_PLATFORM_REGISTER_REPLY = 0x8100;
    public static final int MSG_SET_TERMINAL_PARAMS = 0x8103;
    public static final int MSG_TEMP_TRACK_CONTROL = 0x8202;
    public static final int MSG_TEXT_MESSAGE_ISSUE = 0x8300;

    public static final byte RESULT_SUCCESS = 0;
    public static final byte RESULT_FAIL = 1;
    public static final byte RESULT_MSG_ERROR = 2;
    public static final byte RESULT_NOT_SUPPORT = 3;
    public static final byte RESULT_ALARM_CONFIRM = 4;

    public static final String DEFAULT_AUTH_CODE = "AUTH2026";
}
