package com.lohit.engine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicLong;

import com.fasterxml.jackson.databind.ObjectMapper;

public class DurableContext {

    private final String workflowId;
    private final AtomicLong sequence = new AtomicLong(0);
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DurableContext(String workflowId) {
        this.workflowId = workflowId;
    }

    /**
     * Primary step method with optional manual ID.
     */
    public <T> T step(String id, Callable<T> fn, Class<T> clazz) throws Exception {

        long seq = sequence.incrementAndGet();

        // 🔥 BONUS: Automatic ID handling
        String baseId = (id == null || id.isBlank()) ? "auto-step" : id;
        String stepKey = baseId + "-" + seq;

        try (Connection conn = DatabaseManager.getConnection()) {

            for (int attempt = 0; attempt < 3; attempt++) {
                try {

                    conn.setAutoCommit(false);

                    String selectSql = """
                            SELECT status, output FROM steps
                            WHERE workflow_id = ? AND step_key = ?
                            """;

                    try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                        ps.setString(1, workflowId);
                        ps.setString(2, stepKey);

                        ResultSet rs = ps.executeQuery();

                        if (rs.next()) {

                            String status = rs.getString("status");

                            // ✅ SUCCESS → skip execution
                            if ("SUCCESS".equals(status)) {
                                String outputJson = rs.getString("output");
                                conn.commit();

                                System.out.println("Skipping already completed step: " + stepKey);

                                return objectMapper.readValue(outputJson, clazz);
                            }

                            // 🔥 IN_PROGRESS → zombie detection
                            if ("IN_PROGRESS".equals(status)) {
                                System.out.println("Detected zombie step, re-executing: " + stepKey);
                            }
                        }
                    }

                    // Mark step as IN_PROGRESS
                    String insertSql = """
                            INSERT OR REPLACE INTO steps
                            (workflow_id, step_key, status)
                            VALUES (?, ?, ?)
                            """;

                    try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                        ps.setString(1, workflowId);
                        ps.setString(2, stepKey);
                        ps.setString(3, "IN_PROGRESS");
                        ps.executeUpdate();
                    }

                    conn.commit();

                    // Execute business logic
                    T result = fn.call();

                    String jsonOutput = objectMapper.writeValueAsString(result);

                    // Update to SUCCESS
                    String updateSql = """
                            UPDATE steps
                            SET status = ?, output = ?, updated_at = CURRENT_TIMESTAMP
                            WHERE workflow_id = ? AND step_key = ?
                            """;

                    try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                        ps.setString(1, "SUCCESS");
                        ps.setString(2, jsonOutput);
                        ps.setString(3, workflowId);
                        ps.setString(4, stepKey);
                        ps.executeUpdate();
                    }

                    conn.commit();
                    return result;

                } catch (SQLException e) {

                    conn.rollback();

                    if (e.getMessage() != null &&
                            e.getMessage().contains("database is locked")) {

                        Thread.sleep(100 * (attempt + 1));
                    } else {
                        throw e;
                    }
                }
            }

            throw new RuntimeException("Repeated SQLITE_BUSY failures");
        }
    }

    // Overloaded step method with automatic ID generation.
     
    public <T> T step(Callable<T> fn, Class<T> clazz) throws Exception {
        return step(null, fn, clazz);
    }
}
