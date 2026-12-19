package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import io.r2dbc.spi.R2dbcException;
import org.springframework.dao.DataAccessException;

import java.util.Optional;

/**
 * What the database really said, behind Spring's translated exception.
 *
 * <p>Spring turns every PostgreSQL error of the SQLSTATE classes 22 and 42 into a {@code BadSqlGrammarException} whose
 * message is only {@code "executeMany; bad SQL grammar [<the statement>]"}: a missing column (42703), a missing
 * privilege (42501) and a value too long for its column (22001) read the same. The SQLSTATE tells them apart; the
 * PostgreSQL message names the column. Neither was reported anywhere, so a failing INSERT on a server whose logs and
 * database are out of reach could not be diagnosed.
 *
 * <p>The SQLSTATE (five characters, no schema detail) is always safe to return. The PostgreSQL message names columns
 * and tables, so it is only returned to the client when {@code tnt.diagnostics.expose-database-cause=true} (a
 * development setting); it is always written to the log.
 */
public final class DatabaseFailure {

    /** SQLSTATE and PostgreSQL message of the failure ({@code sqlState} is {@code null} when the driver gave none). */
    public record Cause(String sqlState, String message) {

        /** {@code " [SQLSTATE 42703]"}, or {@code ""} when the driver reported none. */
        public String sqlStateSuffix() {
            return sqlState == null || sqlState.isBlank() ? "" : " [SQLSTATE " + sqlState + "]";
        }
    }

    private DatabaseFailure() {
    }

    /** The database cause of {@code error}, empty when {@code error} is not a database failure. */
    public static Optional<Cause> of(Throwable error) {
        boolean dataAccess = false;
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof R2dbcException r2dbc) {
                return Optional.of(new Cause(r2dbc.getSqlState(), r2dbc.getMessage()));
            }
            dataAccess |= t instanceof DataAccessException;
            if (t.getCause() == t) {
                break;
            }
        }
        return dataAccess ? Optional.of(new Cause(null, rootMessage(error))) : Optional.empty();
    }

    private static String rootMessage(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage();
    }
}
