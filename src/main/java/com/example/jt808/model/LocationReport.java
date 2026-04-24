package com.example.jt808.model;

public record LocationReport(
        long alarmFlag,
        long status,
        double latitude,
        double longitude,
        int altitude,
        double speed,
        int direction,
        String timeBcd
) {
}
