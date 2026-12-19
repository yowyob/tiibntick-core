package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import io.r2dbc.spi.R2dbcBadGrammarException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.r2dbc.BadSqlGrammarException;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseFailureTest {

    @Test
    @DisplayName("the SQLSTATE and the PostgreSQL message are found behind Spring's translated exception")
    void behindBadSqlGrammar() {
        var error = new BadSqlGrammarException("executeMany", "INSERT INTO t (a) VALUES ($1)",
                new R2dbcBadGrammarException("column \"designation\" of relation \"tnt_parcels\" does not exist", "42703"));

        var cause = DatabaseFailure.of(error).orElseThrow();

        assertThat(cause.sqlState()).isEqualTo("42703");
        assertThat(cause.message()).contains("column \"designation\"");
        assertThat(cause.sqlStateSuffix()).isEqualTo(" [SQLSTATE 42703]");
    }

    @Test
    @DisplayName("a data-access failure without driver detail still counts, with no SQLSTATE")
    void dataAccessWithoutDriverDetail() {
        var cause = DatabaseFailure.of(new DataAccessResourceFailureException("Failed to obtain R2DBC Connection",
                new IllegalStateException("pool exhausted"))).orElseThrow();

        assertThat(cause.sqlState()).isNull();
        assertThat(cause.message()).isEqualTo("pool exhausted");
        assertThat(cause.sqlStateSuffix()).isEmpty();
    }

    @Test
    @DisplayName("anything else is not a database failure")
    void notADatabaseFailure() {
        assertThat(DatabaseFailure.of(new IllegalStateException("x"))).isEmpty();
        assertThat(DatabaseFailure.of(null)).isEmpty();
    }
}
