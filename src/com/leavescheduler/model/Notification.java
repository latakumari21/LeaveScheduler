package com.leavescheduler.model;

import java.time.LocalDateTime;

/**
 * Represents an automated email/system notification delivered to a user.
 */
public class Notification {
    private final String id;
    private final String recipientEmail;
    private final String subject;
    private final String body;
    private final LocalDateTime timestamp;
    private boolean read;

    public Notification(
            String id,
            String recipientEmail,
            String subject,
            String body,
            LocalDateTime timestamp) {
        this.id = id;
        this.recipientEmail = recipientEmail.toLowerCase();
        this.subject = subject;
        this.body = body;
        this.timestamp = timestamp;
        this.read = false;
    }

    public String getId() {
        return id;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isRead() {
        return read;
    }

    public void markAsRead() {
        this.read = true;
    }
}
