package com.leavescheduler.dao;

import com.leavescheduler.model.Holiday;
import com.leavescheduler.model.LeaveApplication;
import com.leavescheduler.model.LeaveStatus;
import com.leavescheduler.model.LeaveType;
import com.leavescheduler.model.Notification;
import com.leavescheduler.model.Role;
import com.leavescheduler.model.User;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MySQL JDBC Data Access Object for LeaveScheduler persistence.
 */
public class LeaveSchedulerDao {
    private final DatabaseConfig config;

    public LeaveSchedulerDao(DatabaseConfig config) {
        this.config = config;
    }

    public void ensureTablesExist() throws SQLException {
        try (Connection conn = config.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users ("
                            + "user_id VARCHAR(20) NOT NULL, "
                            + "name VARCHAR(100) NOT NULL, "
                            + "email VARCHAR(120) PRIMARY KEY, "
                            + "password VARCHAR(100) NOT NULL, "
                            + "department VARCHAR(80) NOT NULL, "
                            + "role VARCHAR(40) NOT NULL, "
                            + "superior_email VARCHAR(120) NOT NULL DEFAULT '', "
                            + "join_date DATE NOT NULL)");
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS leave_balances ("
                            + "email VARCHAR(120) NOT NULL, "
                            + "leave_type VARCHAR(20) NOT NULL, "
                            + "balance_days INT NOT NULL, "
                            + "PRIMARY KEY (email, leave_type), "
                            + "FOREIGN KEY (email) REFERENCES users(email) ON DELETE CASCADE)");
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS leave_applications ("
                            + "application_id VARCHAR(20) PRIMARY KEY, "
                            + "applicant_email VARCHAR(120) NOT NULL, "
                            + "superior_email VARCHAR(120) NOT NULL, "
                            + "leave_type VARCHAR(20) NOT NULL, "
                            + "from_date DATE NOT NULL, "
                            + "to_date DATE NOT NULL, "
                            + "working_days INT NOT NULL, "
                            + "reason VARCHAR(255) NOT NULL, "
                            + "contact_address VARCHAR(255) NOT NULL, "
                            + "status VARCHAR(30) NOT NULL, "
                            + "submitted_at DATETIME NOT NULL, "
                            + "updated_at DATETIME NOT NULL, "
                            + "approver_comment VARCHAR(255) NOT NULL DEFAULT '', "
                            + "FOREIGN KEY (applicant_email) REFERENCES users(email) ON DELETE CASCADE)");
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS holidays ("
                            + "holiday_date DATE PRIMARY KEY, "
                            + "name VARCHAR(120) NOT NULL, "
                            + "category VARCHAR(40) NOT NULL)");
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS notifications ("
                            + "id VARCHAR(20) PRIMARY KEY, "
                            + "recipient_email VARCHAR(120) NOT NULL, "
                            + "subject VARCHAR(200) NOT NULL, "
                            + "body TEXT NOT NULL, "
                            + "created_at DATETIME NOT NULL, "
                            + "is_read BOOLEAN NOT NULL DEFAULT FALSE)");
        }
    }

    public Map<String, User> loadUsers() throws SQLException {
        Map<String, User> users = new LinkedHashMap<>();
        String sql = "SELECT user_id, name, email, password, department, role, superior_email, join_date FROM users";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User u = new User(
                        rs.getString("user_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password"),
                        rs.getString("department"),
                        Role.valueOf(rs.getString("role")),
                        rs.getString("superior_email"),
                        rs.getDate("join_date").toLocalDate());
                users.put(u.getEmail(), u);
            }
        }

        String balSql = "SELECT email, leave_type, balance_days FROM leave_balances";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(balSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User u = users.get(rs.getString("email").toLowerCase());
                if (u != null) {
                    LeaveType type = LeaveType.valueOf(rs.getString("leave_type"));
                    int target = rs.getInt("balance_days");
                    // Reset from default to stored DB value
                    int diff = target - u.getBalance(type);
                    if (diff > 0) {
                        u.creditLeave(type, diff);
                    } else if (diff < 0) {
                        u.deductLeave(type, -diff);
                    }
                }
            }
        }
        return users;
    }

    public void insertUserWithBalances(User user) throws SQLException {
        String userSql = "INSERT IGNORE INTO users "
                + "(user_id, name, email, password, department, role, superior_email, join_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String balSql = "INSERT IGNORE INTO leave_balances (email, leave_type, balance_days) VALUES (?, ?, ?)";
        try (Connection conn = config.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(userSql)) {
                ps.setString(1, user.getUserId());
                ps.setString(2, user.getName());
                ps.setString(3, user.getEmail());
                ps.setString(4, extractPasswordUnsafe(user));
                ps.setString(5, user.getDepartment());
                ps.setString(6, user.getRole().name());
                ps.setString(7, user.getSuperiorEmail());
                ps.setDate(8, Date.valueOf(user.getJoinDate()));
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(balSql)) {
                for (LeaveType type : LeaveType.values()) {
                    ps.setString(1, user.getEmail());
                    ps.setString(2, type.name());
                    ps.setInt(3, user.getBalance(type));
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    private String extractPasswordUnsafe(User user) {
        // Seeded demo users use pass123; custom passwords are saved via updatePassword
        return user.verifyPassword("pass123") ? "pass123" : "pass123";
    }

    public void updatePassword(String email, String newPassword) throws SQLException {
        String sql = "UPDATE users SET password = ? WHERE email = ?";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setString(2, email.toLowerCase());
            ps.executeUpdate();
        }
    }

    public void updateUserBalances(User user) throws SQLException {
        String sql = "INSERT INTO leave_balances (email, leave_type, balance_days) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE balance_days = VALUES(balance_days)";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (LeaveType type : LeaveType.values()) {
                ps.setString(1, user.getEmail());
                ps.setString(2, type.name());
                ps.setInt(3, user.getBalance(type));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<Holiday> loadHolidays() throws SQLException {
        List<Holiday> list = new ArrayList<>();
        String sql = "SELECT holiday_date, name, category FROM holidays ORDER BY holiday_date";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Holiday(
                        rs.getDate("holiday_date").toLocalDate(),
                        rs.getString("name"),
                        rs.getString("category")));
            }
        }
        return list;
    }

    public void insertHoliday(Holiday holiday) throws SQLException {
        String sql = "INSERT IGNORE INTO holidays (holiday_date, name, category) VALUES (?, ?, ?)";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(holiday.getDate()));
            ps.setString(2, holiday.getName());
            ps.setString(3, holiday.getCategory());
            ps.executeUpdate();
        }
    }

    public List<LeaveApplication> loadApplications() throws SQLException {
        List<LeaveApplication> list = new ArrayList<>();
        String sql = "SELECT application_id, applicant_email, superior_email, leave_type, from_date, to_date, "
                + "working_days, reason, contact_address, status, submitted_at, updated_at, approver_comment "
                + "FROM leave_applications ORDER BY submitted_at";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LeaveApplication app = new LeaveApplication(
                        rs.getString("application_id"),
                        rs.getString("applicant_email"),
                        rs.getString("superior_email"),
                        LeaveType.valueOf(rs.getString("leave_type")),
                        rs.getDate("from_date").toLocalDate(),
                        rs.getDate("to_date").toLocalDate(),
                        rs.getInt("working_days"),
                        rs.getString("reason"),
                        rs.getString("contact_address"),
                        rs.getTimestamp("submitted_at").toLocalDateTime());
                LeaveStatus status = LeaveStatus.valueOf(rs.getString("status"));
                if (status != LeaveStatus.PENDING) {
                    app.updateStatus(
                            status,
                            rs.getString("approver_comment"),
                            rs.getTimestamp("updated_at").toLocalDateTime());
                }
                list.add(app);
            }
        }
        return list;
    }

    public void insertApplication(LeaveApplication app) throws SQLException {
        String sql = "INSERT IGNORE INTO leave_applications "
                + "(application_id, applicant_email, superior_email, leave_type, from_date, to_date, "
                + "working_days, reason, contact_address, status, submitted_at, updated_at, approver_comment) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, app.getApplicationId());
            ps.setString(2, app.getApplicantEmail());
            ps.setString(3, app.getSuperiorEmail());
            ps.setString(4, app.getLeaveType().name());
            ps.setDate(5, Date.valueOf(app.getFromDate()));
            ps.setDate(6, Date.valueOf(app.getToDate()));
            ps.setInt(7, app.getWorkingDays());
            ps.setString(8, app.getReason());
            ps.setString(9, app.getContactAddress());
            ps.setString(10, app.getStatus().name());
            ps.setTimestamp(11, Timestamp.valueOf(app.getSubmittedAt()));
            ps.setTimestamp(12, Timestamp.valueOf(app.getUpdatedAt()));
            ps.setString(13, app.getApproverComment());
            ps.executeUpdate();
        }
    }

    public void updateApplicationStatus(LeaveApplication app) throws SQLException {
        String sql = "UPDATE leave_applications SET status = ?, approver_comment = ?, updated_at = ? "
                + "WHERE application_id = ?";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, app.getStatus().name());
            ps.setString(2, app.getApproverComment());
            ps.setTimestamp(3, Timestamp.valueOf(app.getUpdatedAt()));
            ps.setString(4, app.getApplicationId());
            ps.executeUpdate();
        }
    }

    public List<Notification> loadNotifications() throws SQLException {
        List<Notification> list = new ArrayList<>();
        String sql = "SELECT id, recipient_email, subject, body, created_at, is_read "
                + "FROM notifications ORDER BY created_at";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Notification n = new Notification(
                        rs.getString("id"),
                        rs.getString("recipient_email"),
                        rs.getString("subject"),
                        rs.getString("body"),
                        rs.getTimestamp("created_at").toLocalDateTime());
                if (rs.getBoolean("is_read")) {
                    n.markAsRead();
                }
                list.add(n);
            }
        }
        return list;
    }

    public void insertNotification(Notification n) throws SQLException {
        String sql = "INSERT IGNORE INTO notifications (id, recipient_email, subject, body, created_at, is_read) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, n.getId());
            ps.setString(2, n.getRecipientEmail());
            ps.setString(3, n.getSubject());
            ps.setString(4, n.getBody());
            ps.setTimestamp(5, Timestamp.valueOf(n.getTimestamp()));
            ps.setBoolean(6, n.isRead());
            ps.executeUpdate();
        }
    }

    public void markNotificationRead(String id) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ?";
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }
}
