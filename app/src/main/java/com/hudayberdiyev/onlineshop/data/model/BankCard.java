package com.hudayberdiyev.onlineshop.data.model;

public class BankCard {
    private String id;
    private String brand;
    private String last4;
    private String holder;
    private String expiry;
    private boolean isDefault;

    public BankCard() {
    }

    public BankCard(String id, String brand, String last4, String holder, String expiry, boolean isDefault) {
        this.id = id;
        this.brand = brand;
        this.last4 = last4;
        this.holder = holder;
        this.expiry = expiry;
        this.isDefault = isDefault;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getLast4() { return last4; }
    public void setLast4(String last4) { this.last4 = last4; }

    public String getHolder() { return holder; }
    public void setHolder(String holder) { this.holder = holder; }

    public String getExpiry() { return expiry; }
    public void setExpiry(String expiry) { this.expiry = expiry; }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }

    public String getMaskedNumber() {
        return brand + " •••• " + last4;
    }
}