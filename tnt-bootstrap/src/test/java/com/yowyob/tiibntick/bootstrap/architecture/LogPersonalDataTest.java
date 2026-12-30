package com.yowyob.tiibntick.bootstrap.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Audit MET-012 / SEC-021: an e-mail address or a phone number never reaches the operation logs in clear. A
 * {@code log.*(...)} statement whose arguments name an address or a number must wrap it in
 * {@code LogMasking} (tnt-common-core), or log an identifier instead. This scan fails on a new offender.
 */
class LogPersonalDataTest {

    private static final Pattern LOG_CALL = Pattern.compile("\\blog\\.(info|warn|error|debug|trace)\\(");
    /** Identifiers that carry a person's address or number (string literals are removed first). */
    private static final Pattern PERSONAL = Pattern.compile(
            "\\b(getEmail|getPhone\\w*|email|phone|phoneNumber|msisdn|recipientEmail|userEmail)\\b\\s*(\\(|,|\\)|$)"
                    + "|\\.(email|phone\\w*)\\(\\)");

    @Test
    void noLogStatementPrintsAnAddressOrANumberUnmasked() throws IOException {
        Path root = repoRoot();
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java"))
                    .filter(f -> f.toString().contains("/src/main/java/"))
                    .filter(f -> !f.toString().contains("/target/") && !f.toString().contains("/tiibntick-platforms/"))
                    .toList()) {
                String rel = root.relativize(p).toString();
                if (rel.startsWith(".")) continue; // hidden folders (agent worktrees, VCS): not modules of this build
                String src = Files.readString(p);
                Matcher m = LOG_CALL.matcher(src);
                while (m.find()) {
                    String statement = statementFrom(src, m.end());
                    String code = statement.replaceAll("\"(\\\\.|[^\"\\\\])*\"", "\"\"");
                    if (code.contains("LogMasking")) continue;
                    if (PERSONAL.matcher(code).find()) {
                        int line = (int) src.substring(0, m.start()).chars().filter(c -> c == '\n').count() + 1;
                        offenders.add(rel + ":" + line);
                    }
                }
            }
        }
        assertThat(offenders).as("log statements printing an e-mail address or a phone number in clear").isEmpty();
    }

    /** The text of the call up to its closing parenthesis (string literals respected). */
    private static String statementFrom(String src, int from) {
        int depth = 1;
        int i = from;
        while (i < src.length() && depth > 0) {
            char c = src.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (c == '"') {
                i++;
                while (i < src.length() && src.charAt(i) != '"') {
                    if (src.charAt(i) == '\\') {
                        i++;
                    }
                    i++;
                }
            }
            i++;
        }
        return src.substring(from, Math.min(i, src.length()));
    }

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.exists(p.resolve("tnt-bootstrap"))) {
            p = p.getParent();
        }
        return p;
    }
}
