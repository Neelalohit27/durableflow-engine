package com.lohit.engine;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:durableflow.db";
    private static HikariDataSource dataSource;

    static {
        init();
    }

    private static void init() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(DB_URL);
        config.setMaximumPoolSize(10);

        dataSource = new HikariDataSource(config);

        try (Connection conn = dataSource.getConnection()) {

            // Enable WAL outside transaction
            conn.setAutoCommit(true);

            try (Statement stmt = conn.createStatement()) {

                stmt.execute("PRAGMA journal_mode=WAL;");
                stmt.execute("PRAGMA synchronous=NORMAL;");

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS steps (
                        workflow_id TEXT NOT NULL,
                        step_key TEXT NOT NULL,
                        status TEXT NOT NULL,
                        output TEXT,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY(workflow_id, step_key)
                    );
                """);

                stmt.execute("CREATE INDEX IF NOT EXISTS idx_workflow ON steps(workflow_id);");
            }

        } catch (SQLException e) {
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        Connection conn = dataSource.getConnection();
        conn.setAutoCommit(false); // manual transaction for step execution
        return conn;
    }

    // ✅ Graceful shutdown for HikariCP
    public static void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            System.out.println("Database connection pool shut down.");
        }
    }
}
