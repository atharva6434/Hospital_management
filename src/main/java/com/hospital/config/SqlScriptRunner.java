package com.hospital.config;

import com.hospital.exception.DataAccessException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses and executes SQL script files (e.g., sql/schema.sql and sql/seed.sql) over JDBC.
 */
public final class SqlScriptRunner {
    private SqlScriptRunner() {}

    public static List<String> parseStatements(String sqlContent) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;

        String[] lines = sqlContent.split("\\R");
        for (String line : lines) {
            String trimmed = line.trim();
            if (!inSingleQuote && (trimmed.isEmpty() || trimmed.startsWith("--"))) {
                continue;
            }
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '\'' && (i == 0 || line.charAt(i - 1) != '\\')) {
                    inSingleQuote = !inSingleQuote;
                    current.append(c);
                } else if (c == ';' && !inSingleQuote) {
                    String stmt = current.toString().trim();
                    if (!stmt.isEmpty()) {
                        statements.add(stmt);
                    }
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
            if (current.length() > 0) {
                current.append('\n');
            }
        }
        String trailing = current.toString().trim();
        if (!trailing.isEmpty()) {
            statements.add(trailing);
        }
        return statements;
    }

    public static int executeFile(Connection conn, Path sqlFile) {
        try {
            String content = Files.readString(sqlFile, StandardCharsets.UTF_8);
            List<String> statements = parseStatements(content);
            int executed = 0;
            try (Statement stmt = conn.createStatement()) {
                for (String sql : statements) {
                    stmt.execute(sql);
                    executed++;
                }
            }
            return executed;
        } catch (IOException e) {
            throw new DataAccessException("Unable to read SQL script: " + sqlFile, e);
        } catch (SQLException e) {
            throw new DataAccessException("Failed executing SQL script " + sqlFile + ": " + e.getMessage(), e);
        }
    }
}
