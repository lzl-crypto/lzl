package com.example.jt808.model;

public record TerminalRegister(
        int provinceId,
        int cityId,
        String manufacturerId,
        String terminalModel,
        String terminalId,
        int plateColor,
        String plateNo
) {
}
