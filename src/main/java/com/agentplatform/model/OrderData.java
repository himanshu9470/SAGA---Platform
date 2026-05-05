package com.agentplatform.model;

/**
 * Shared data payload for order-processing sagas.
 * Used by both the demo runner and the REST API.
 */
public class OrderData {

    private String orderId;
    private double amount;
    private String paymentId;
    private boolean approved;

    public OrderData() {}

    public OrderData(String orderId, double amount) {
        this.orderId = orderId;
        this.amount = amount;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
}
