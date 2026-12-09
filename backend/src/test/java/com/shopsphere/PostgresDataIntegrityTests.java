package com.shopsphere;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.sql.Connection;

import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class PostgresDataIntegrityTests {
    @Autowired JdbcTemplate jdbc;

    @Test
    void databaseRejectsBlankNamesNegativeValuesAndNullStock() throws Exception {
        try (Connection connection = jdbc.getDataSource().getConnection()) {
            assumeTrue("PostgreSQL".equals(connection.getMetaData().getDatabaseProductName()),
                "This test verifies the PostgreSQL Flyway constraints.");
        }
        Long before = jdbc.queryForObject("select count(*) from products", Long.class);

        assertThrows(DataIntegrityViolationException.class,
            () -> insertProduct("", BigDecimal.ONE, 0));
        assertThrows(DataIntegrityViolationException.class,
            () -> insertProduct("Integrity check", BigDecimal.valueOf(-1), 0));
        assertThrows(DataIntegrityViolationException.class,
            () -> insertProduct("Integrity check", BigDecimal.ONE, -1));
        assertThrows(DataIntegrityViolationException.class,
            () -> jdbc.update("insert into products(name, price, stock, active, version) values (?, ?, null, true, 0)",
                "Integrity check", BigDecimal.ONE));

        assertEquals(before, jdbc.queryForObject("select count(*) from products", Long.class));
    }

    private void insertProduct(String name, BigDecimal price, Integer stock) {
        jdbc.update("insert into products(name, price, stock, active, version) values (?, ?, ?, true, 0)",
            name, price, stock);
    }
}
