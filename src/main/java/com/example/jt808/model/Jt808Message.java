package com.example.jt808.model;

public class Jt808Message {
    private int messageId;
    private int bodyProps;
    private String terminalPhone;
    private int flowId;
    private int totalPackage;
    private int packageSeq;
    private byte[] body;

    public int getMessageId() {
        return messageId;
    }

    public void setMessageId(int messageId) {
        this.messageId = messageId;
    }

    public int getBodyProps() {
        return bodyProps;
    }

    public void setBodyProps(int bodyProps) {
        this.bodyProps = bodyProps;
    }

    public String getTerminalPhone() {
        return terminalPhone;
    }

    public void setTerminalPhone(String terminalPhone) {
        this.terminalPhone = terminalPhone;
    }

    public int getFlowId() {
        return flowId;
    }

    public void setFlowId(int flowId) {
        this.flowId = flowId;
    }

    public int getTotalPackage() {
        return totalPackage;
    }

    public void setTotalPackage(int totalPackage) {
        this.totalPackage = totalPackage;
    }

    public int getPackageSeq() {
        return packageSeq;
    }

    public void setPackageSeq(int packageSeq) {
        this.packageSeq = packageSeq;
    }

    public byte[] getBody() {
        return body;
    }

    public void setBody(byte[] body) {
        this.body = body;
    }

    public int bodyLength() {
        return bodyProps & 0x03FF;
    }

    public boolean isSubPackage() {
        return (bodyProps & 0x2000) != 0;
    }
}
