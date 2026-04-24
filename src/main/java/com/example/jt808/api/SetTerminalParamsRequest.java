package com.example.jt808.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class SetTerminalParamsRequest {
    @NotBlank
    private String terminalPhone;

    @NotEmpty
    @Valid
    private List<ParamItem> params;

    @Min(1000)
    @Max(60000)
    private Long timeoutMs;

    public String getTerminalPhone() {
        return terminalPhone;
    }

    public void setTerminalPhone(String terminalPhone) {
        this.terminalPhone = terminalPhone;
    }

    public List<ParamItem> getParams() {
        return params;
    }

    public void setParams(List<ParamItem> params) {
        this.params = params;
    }

    public Long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public static class ParamItem {
        @NotNull
        private Long id;

        @NotBlank
        private String valueHex;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getValueHex() {
            return valueHex;
        }

        public void setValueHex(String valueHex) {
            this.valueHex = valueHex;
        }
    }
}
