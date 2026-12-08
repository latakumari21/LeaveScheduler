package com.leavescheduler.service;

import com.leavescheduler.dao.LeaveSchedulerDao;
import com.leavescheduler.model.Notification;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simulates automatic intranet email notifications to employees and superiors.
 */
public class NotificationService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final List<Notification> notifications = new ArrayList<>();
    private final AtomicInteger counter = new AtomicInteger(1);
    private LeaveSchedulerDao dao;

    public void setDao(LeaveSchedulerDao dao) {
        this.dao = dao;
    }

    public void loadExisting(List<Notification> existing) {
        notifications.clear();
        notifications.addAll(existing);
        int maxNum = 0;
        for (Notification n : existing) {
            if (n.getId().startsWith("NTF-")) {
                try {
                    maxNum = Math.max(maxNum, Integer.parseInt(n.getId().substring(4)));
                } catch (NumberFormatException ignored) {}
            }
        }
        counter.set(maxNum + 1);
    }

    public void sendEmail(String recipientEmail, String subject, String body) {
        if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
            return;
        }
        String id = String.format("NTF-%04d", counter.getAndIncrement());
        Notification n = new Notification(id, recipientEmail.trim(), subject, body, LocalDateTime.now());
        notifications.add(n);
        if (dao != null) {
            try {
                dao.insertNotification(n);
            } catch (SQLException e) {
                System.out.println("  [DB-WARN] Could not save notification: " + e.getMessage());
            }
        }
        System.out.println("  [AUTO-EMAIL -> " + n.getRecipientEmail() + "] " + subject);
    }

    public void notifyApplicantAndSuperior(
            String applicantEmail,
            String superiorEmail,
            String subject,
            String details) {
        sendEmail(applicantEmail, subject, details);
        if (superiorEmail != null && !superiorEmail.trim().isEmpty()
                && !superiorEmail.equalsIgnoreCase(applicantEmail)) {
            sendEmail(superiorEmail, subject, details);
        }
    }

    public List<Notification> getInboxFor(String email) {
        List<Notification> inbox = new ArrayList<>();
        String target = email.toLowerCase();
        for (Notification n : notifications) {
            if (n.getRecipientEmail().equals(target)) {
                inbox.add(n);
            }
        }
        return inbox;
    }

    public int countUnreadFor(String email) {
        int unread = 0;
        for (Notification n : getInboxFor(email)) {
            if (!n.isRead()) {
                unread++;
            }
        }
        return unread;
    }

    public void printInboxFor(String email) {
        List<Notification> inbox = getInboxFor(email);
        if (inbox.isEmpty()) {
            System.out.println("No notifications in your inbox.");
            return;
        }
        System.out.println("\n--- Email / Notification Inbox (" + email + ") ---");
        for (int i = inbox.size() - 1; i >= 0; i--) {
            Notification n = inbox.get(i);
            String tag = n.isRead() ? "[READ]" : "[NEW ]";
            System.out.printf("%s %s | %s | %s%n",
                    tag, n.getTimestamp().format(FMT), n.getSubject(), n.getBody());
            if (!n.isRead()) {
                n.markAsRead();
                if (dao != null) {
                    try {
                        dao.markNotificationRead(n.getId());
                    } catch (SQLException ignored) {}
                }
            }
        }
    }
}
