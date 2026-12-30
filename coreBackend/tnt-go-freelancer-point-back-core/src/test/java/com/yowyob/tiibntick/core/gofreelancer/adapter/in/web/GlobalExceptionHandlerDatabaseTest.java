package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import io.r2dbc.spi.R2dbcBadGrammarException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.r2dbc.BadSqlGrammarException;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A database failure of the Go path answered "executeMany; bad SQL grammar [INSERT …]" and nothing else: a missing
 * column (42703), a value too long (22001) and a missing privilege (42501) read the same. The SQLSTATE is now always
 * in the message; the PostgreSQL message (it names the column) only when the development setting is on.
 */
class GlobalExceptionHandlerDatabaseTest {

    private static BadSqlGrammarException tooLong() {
        return new BadSqlGrammarException("executeMany", "INSERT INTO \"tnt_parcels\" (\"id\") VALUES ($1)",
                new R2dbcBadGrammarException("value too long for type character varying(1000)", "22001"));
    }

    private static String messageOf(GlobalExceptionHandler handler, Exception error) {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/delivery-needs"));
        var holder = new String[1];
        StepVerifier.create(handler.handleGenericException(error, exchange)).assertNext(r -> {
            assertThat(r.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            holder[0] = r.getBody().getMessage();
        }).verifyComplete();
        return holder[0];
    }

    @Test
    @DisplayName("default: the SQLSTATE is reported, the PostgreSQL message (column names) is not")
    void sqlStateOnly() {
        String message = messageOf(new GlobalExceptionHandler(), tooLong());

        assertThat(message).contains("[SQLSTATE 22001]");
        assertThat(message).doesNotContain("value too long").doesNotContain("bad SQL grammar");
    }

    @Test
    @DisplayName("tnt.diagnostics.expose-database-cause=true: the PostgreSQL message is added")
    void exposedCause() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ReflectionTestUtils.setField(handler, "exposeDatabaseCause", true);

        assertThat(messageOf(handler, tooLong()))
                .contains("[SQLSTATE 22001]").contains("value too long for type character varying(1000)");
    }

    @Test
    @DisplayName("an unexpected exception never returns its message (it may name internals), only a reference")
    void otherFailuresDoNotLeak() {
        assertThat(messageOf(new GlobalExceptionHandler(), new RuntimeException("jdbc:postgresql://db-internal:5432")))
                .startsWith("An unexpected error occurred (ref ").doesNotContain("db-internal");
    }
}
