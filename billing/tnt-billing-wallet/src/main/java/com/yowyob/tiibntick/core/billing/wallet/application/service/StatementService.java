package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.StatementLine;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * The monthly statement of a party paid through the Core (D-369): a relay point (custody fees), an agency (its share of
 * the deliveries of its couriers), a courier (his deliveries). Built from the recorded settlements of the month (UTC),
 * with a CSV export.
 */
@Service
public class StatementService {

    /** The statement of one party for one month; totals are per status, in the currency of the lines. */
    public record Statement(UUID partyId, String month, String currency, List<StatementLine> lines, BigDecimal paid,
                            BigDecimal unpaid, BigDecimal commission) {
    }

    private final IMoneyBookRepository book;

    public StatementService(IMoneyBookRepository book) {
        this.book = book;
    }

    /** @param month {@code YYYY-MM}; {@link IllegalArgumentException} (400) when malformed */
    public Mono<Statement> statement(UUID partyId, String month) {
        return statement(partyId, month, null);
    }

    /** The statement of a person and, when given, of the organisation he acts for (a relay, an agency). */
    public Mono<Statement> statement(UUID partyId, String month, UUID alsoOrganizationId) {
        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (RuntimeException e) {
            return Mono.error(new IllegalArgumentException("The month must be YYYY-MM"));
        }
        Instant from = ym.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant to = ym.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        reactor.core.publisher.Flux<StatementLine> source = book.statementLines(partyId, from, to);
        if (alsoOrganizationId != null && !alsoOrganizationId.equals(partyId)) {
            source = source.concatWith(book.statementLines(alsoOrganizationId, from, to))
                    .sort(java.util.Comparator.comparing(StatementLine::at,
                            java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())));
        }
        return source.collectList().map(lines -> {
            BigDecimal paid = BigDecimal.ZERO;
            BigDecimal unpaid = BigDecimal.ZERO;
            BigDecimal commission = BigDecimal.ZERO;
            for (StatementLine l : lines) {
                BigDecimal a = l.amount() == null ? BigDecimal.ZERO : l.amount();
                if ("UNPAID".equals(l.status())) {
                    unpaid = unpaid.add(a);
                } else {
                    paid = paid.add(a);
                }
                commission = commission.add(l.commission() == null ? BigDecimal.ZERO : l.commission());
            }
            return new Statement(partyId, ym.toString(), lines.isEmpty() ? "XAF" : lines.get(0).currency(), lines,
                    paid, unpaid, commission);
        });
    }

    /** CSV of a statement: one line per settlement, then the totals; text fields are escaped and formula-safe. */
    public static String toCsv(Statement s) {
        StringBuilder sb = new StringBuilder("date,type,reference,method,status,amount,commission,currency\n");
        for (StatementLine l : s.lines()) {
            sb.append(l.at()).append(',').append(cell(l.referenceType())).append(',').append(l.referenceId()).append(',')
                    .append(cell(l.method())).append(',').append(cell(l.status())).append(',')
                    .append(plain(l.amount())).append(',').append(plain(l.commission())).append(',')
                    .append(cell(l.currency())).append('\n');
        }
        sb.append("TOTAL_PAID,,,,,").append(plain(s.paid())).append(",").append(plain(s.commission())).append(',')
                .append(cell(s.currency())).append('\n');
        sb.append("TOTAL_UNPAID,,,,,").append(plain(s.unpaid())).append(",,").append(cell(s.currency())).append('\n');
        return sb.toString();
    }

    private static String plain(BigDecimal v) {
        return v == null ? "0" : v.toPlainString();
    }

    /** Quotes when needed and neutralises a leading formula character (CSV injection). */
    static String cell(String v) {
        if (v == null) {
            return "";
        }
        String t = v.replace("\r", " ").replace("\n", " ");
        if (!t.isEmpty() && "=+-@".indexOf(t.charAt(0)) >= 0) {
            t = "'" + t;
        }
        return t.contains(",") || t.contains("\"") ? "\"" + t.replace("\"", "\"\"") + "\"" : t;
    }
}
