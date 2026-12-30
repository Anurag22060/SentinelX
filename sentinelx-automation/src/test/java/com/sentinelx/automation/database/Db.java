package com.sentinelx.automation.database;

import com.sentinelx.automation.config.Config;
import java.sql.*;
import java.util.*;

/** Read-only JDBC access used to verify what the API actually persisted. */
public final class Db {
    private Db() {
    }

    private static Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(
                Config.get("db.url"), Config.get("db.username"), Config.required("db.password"));
        connection.setReadOnly(true);
        return connection;
    }

    /** Runs a statement that must be refused; it is rolled back even if the database accepts it. */
    public static String rejectionOf(String sql) {
        try (Connection c = DriverManager.getConnection(Config.get("db.url"), Config.get("db.username"),
                Config.required("db.password")); Statement statement = c.createStatement()) {
            c.setAutoCommit(false);
            try {
                statement.executeUpdate(sql);
                return "accepted";
            } finally {
                c.rollback();
            }
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    public static List<Map<String, Object>> query(String sql, Object... args) {
        try (Connection c = open(); PreparedStatement statement = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            try (ResultSet rs = statement.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                ResultSetMetaData meta = rs.getMetaData();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) row.put(meta.getColumnLabel(i), rs.getObject(i));
                    rows.add(row);
                }
                return rows;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed: " + sql, e);
        }
    }

    public static Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = query(sql, args);
        if (rows.size() != 1) throw new AssertionError("Expected exactly one row, found " + rows.size() + " for " + sql);
        return rows.getFirst();
    }

    public static long count(String sql, Object... args) {
        return ((Number) one(sql, args).values().iterator().next()).longValue();
    }
}
