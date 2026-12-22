package com.hudayberdiyev.onlineshop.data.model;

import com.google.firebase.Timestamp;

public class SupportChat {
    private String clientUid;
    private String clientName;
    private String clientEmail;
    private String lastMessage;
    private String lastSenderRole;
    private Timestamp updatedAt;

    public SupportChat() {}

    public String getClientUid() { return clientUid; }
    public void setClientUid(String clientUid) { this.clientUid = clientUid; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getClientEmail() { return clientEmail; }
    public void setClientEmail(String clientEmail) { this.clientEmail = clientEmail; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public String getLastSenderRole() { return lastSenderRole; }
    public void setLastSenderRole(String lastSenderRole) { this.lastSenderRole = lastSenderRole; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}