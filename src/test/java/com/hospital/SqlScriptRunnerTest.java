package com.hospital;

import com.hospital.config.SqlScriptRunner;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.*;

public class SqlScriptRunnerTest {

    @Test
    public void parsesSchemaAndSeedScriptsCleanly() throws Exception {
        String schemaSql = Files.readString(Path.of("sql", "schema.sql"), StandardCharsets.UTF_8);
        List<String> schemaStmts = SqlScriptRunner.parseStatements(schemaSql);
        assertTrue("Expected at least 15 schema statements", schemaStmts.size() >= 15);
        assertTrue(schemaStmts.stream().anyMatch(s -> s.contains("CREATE TABLE IF NOT EXISTS patients")));
        assertTrue(schemaStmts.stream().anyMatch(s -> s.contains("CREATE OR REPLACE VIEW v_active_admissions")));

        String seedSql = Files.readString(Path.of("sql", "seed.sql"), StandardCharsets.UTF_8);
        List<String> seedStmts = SqlScriptRunner.parseStatements(seedSql);
        assertTrue("Expected at least 10 seed statements", seedStmts.size() >= 10);
        assertTrue(seedStmts.stream().anyMatch(s -> s.startsWith("INSERT INTO doctors")));
    }

    @Test
    public void preservesSemicolonsInsideStringLiterals() {
        String sql = "-- comment\nINSERT INTO notes (body) VALUES ('hello; world');\nSELECT 1;";
        List<String> stmts = SqlScriptRunner.parseStatements(sql);
        assertEquals(2, stmts.size());
        assertEquals("INSERT INTO notes (body) VALUES ('hello; world')", stmts.get(0));
        assertEquals("SELECT 1", stmts.get(1));
    }
}
