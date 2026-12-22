package com.hudayberdiyev.onlineshop.data.model;

import com.google.firebase.Timestamp;

import java.util.List;

public class Order {
    private String id;
    private String userId;
    private String userEmail;
    private List<CartItem> items;
    private double total;
    private String paymentMethod;
    private String address;
    private String status;
    private String returnReason;
    private String returnCode;
    private String refundCard;
    private Timestamp createdAt;

    public Order() {}

    public Order(String id, String userId, String userEmail, List<CartItem> items,
                 double total, String paymentMethod, String address, String status, Timestamp createdAt) {
        this.id = id;
        this.userId = userId;
        this.userEmail = userEmail;
        this.items = items;
        this.total = total;
        this.paymentMethod = paymentMethod;
        this.address = address;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReturnReason() { return returnReason; }
    public void setReturnReason(String returnReason) { this.returnReason = returnReason; }

    public String getReturnCode() { return returnCode; }
    public void setReturnCode(String returnCode) { this.returnCode = returnCode; }

    public String getRefundCard() { return refundCard; }
    public void setRefundCard(String refundCard) { this.refundCard = refundCard; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}