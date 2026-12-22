package com.hudayberdiyev.onlineshop.data.model;

import com.google.firebase.Timestamp;

public class Review {
    private String id;
    private String userId;
    private String userName;
    private float rating;
    private String comment;
    private Timestamp createdAt;
    private String adminReply;
    private Timestamp adminReplyAt;

    public Review() {}

    public Review(String userId, String userName, float rating, String comment, Timestamp createdAt) {
        this.userId = userId;
        this.userName = userName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public float getRating() { return rating; }
    public void setRating(float rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getAdminReply() { return adminReply; }
    public void setAdminReply(String adminReply) { this.adminReply = adminReply; }

    public Timestamp getAdminReplyAt() { return adminReplyAt; }
    public void setAdminReplyAt(Timestamp adminReplyAt) { this.adminReplyAt = adminReplyAt; }
}