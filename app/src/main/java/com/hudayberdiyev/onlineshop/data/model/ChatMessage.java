package com.hudayberdiyev.onlineshop.data.model;

import com.google.firebase.Timestamp;

public class ChatMessage {
    private String id;
    private String senderUid;
    private String senderName;
    private String senderRole;
    private String text;
    private Timestamp createdAt;

    public ChatMessage() {
    }

    public ChatMessage(String senderUid, String senderName, String senderRole, String text, Timestamp createdAt) {
        this.senderUid = senderUid;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.text = text;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSenderUid() { return senderUid; }
    public void setSenderUid(String senderUid) { this.senderUid = senderUid; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}