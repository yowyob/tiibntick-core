package com.yowyob.tiibntick.core.accounting.application.service;

import com.yowyob.tiibntick.core.accounting.application.port.in.*;
import com.yowyob.tiibntick.core.accounting.domain.model.Account;
import com.yowyob.tiibntick.core.accounting.application.port.out.*;
import com.yowyob.tiibntick.core.accounting.domain.event.AccountingPeriodClosedEvent;
import com.yowyob.tiibntick.core.accounting.domain.model.*;
import com.yowyob.tiibntick.core.accounting.domain.service.OhadaChartOfAccountsInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Central application service for tnt-accounting-core.
 *
 * <p>Chart of accounts management, period lifecycle and read access to the local journal.
 * The books themselves are written in the Kernel accounting service (D-118): the local journal
 * is read-only, its running balances are no longer fed, and the local statements (trial balance,
 * income statement, balance sheet) were retired for that reason (audit BIL-014).</p>
 *
 * @author MANFOUO Braun
 */
@Service
public class AccountingApplicationService implements
        CreateAccountUseCase,
        GetAccountUseCase,
        ListAccountsUseCase,
        InitializeOhadaChartUseCase,
        InitializeFreelancerOrgAccountsUseCase,
        CloseAccountingPeriodUseCase,
        GetJournalEntryUseCase {

    private static final Logger log = LoggerFactory.getLogger(AccountingApplicationService.class);

    private final AccountRepository accountRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final AccountingPeriodRepository accountingPeriodRepository;
    private final AccountingEventPublisher eventPublisher;
    private final OhadaChartOfAccountsInitializer chartInitializer;

    public AccountingApplicationService(
            AccountRepository accountRepository,
            JournalEntryRepository journalEntryRepository,
            AccountingPeriodRepository accountingPeriodRepository,
            AccountingEventPublisher eventPublisher,
            OhadaChartOfAccountsInitializer chartInitializer) {
        this.accountRepository = accountRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.accountingPeriodRepository = accountingPeriodRepository;
        this.eventPublisher = eventPublisher;
        this.chartInitializer = chartInitializer;
    }

    // ─── CreateAccountUseCase ─────────────────────────────────────────────────

    @Override
    public Mono<Account> createAccount(CreateAccountCommand command) {
        return accountRepository.existsByCode(command.tenantId(), command.code())
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(new IllegalStateException(
                                "Account code already exists: " + command.code()));
                    }
                    Account account = Account.create(command.tenantId(), command.code(), command.name(),
                            command.type(), command.currency(), command.parentAccountId());
                    return accountRepository.save(account);
                });
    }

    // ─── GetAccountUseCase ────────────────────────────────────────────────────

    @Override
    public Mono<Account> getAccount(UUID tenantId, UUID accountId) {
        return accountRepository.findById(tenantId, accountId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found: " + accountId)));
    }

    @Override
    public Mono<Account> getAccountByCode(UUID tenantId, String code) {
        return accountRepository.findByCode(tenantId, code)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found for code: " + code)));
    }

    // ─── ListAccountsUseCase ──────────────────────────────────────────────────

    @Override
    public Flux<Account> listAccounts(UUID tenantId, boolean activeOnly) {
        return accountRepository.findByTenantId(tenantId, activeOnly);
    }

    // ─── InitializeOhadaChartUseCase ──────────────────────────────────────────

    @Override
    public Mono<Void> initializeForTenant(UUID tenantId, String defaultCurrency) {
        return accountRepository.existsByCode(tenantId, "101000")
                .flatMap(alreadySeeded -> {
                    if (alreadySeeded) return Mono.empty();
                    List<Account> accounts = chartInitializer.buildDefaultAccounts(tenantId, defaultCurrency);
                    return accountRepository.saveAll(accounts).then();
                });
    }

    // ─── CloseAccountingPeriodUseCase ─────────────────────────────────────────

    @Transactional
    @Override
    public Mono<AccountingPeriod> closePeriod(UUID tenantId, int year, int month, String closedByUserId) {
        return accountingPeriodRepository.findByTenantIdAndYearAndMonth(tenantId, year, month)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Accounting period not found: " + year + "-" + month)))
                .map(AccountingPeriod::close)
                .flatMap(accountingPeriodRepository::save)
                .flatMap(closed -> eventPublisher
                        .publishPeriodClosed(AccountingPeriodClosedEvent.of(closed))
                        .thenReturn(closed));
    }

    // ─── GetJournalEntryUseCase ───────────────────────────────────────────────

    @Override
    public Mono<JournalEntry> getJournalEntry(UUID tenantId, UUID journalEntryId) {
        return journalEntryRepository.findById(tenantId, journalEntryId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "JournalEntry not found: " + journalEntryId)));
    }

    @Override
    public Flux<JournalEntry> listJournalEntries(UUID tenantId, UUID organizationId, YearMonth period) {
        return journalEntryRepository.findByTenantIdAndOrganizationIdAndPeriod(
                tenantId, organizationId, period);
    }
    // ── : FreelancerOrg account initialization ─────────────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>Seeds 3 OHADA accounts for the FreelancerOrg. Idempotent — existing
     * accounts (identified by code) are returned without creating duplicates.
     */
    @Override
    public Flux<Account> initializeFreelancerOrgAccounts(UUID tenantId, String freelancerOrgId,
                                                          String orgTradeName, String defaultCurrency) {
        log.info("Initializing FreelancerOrg OHADA accounts for orgId={} tenant={}", freelancerOrgId, tenantId);
        java.util.List<Account> seeds = chartInitializer.buildFreelancerOrgAccounts(
                tenantId, freelancerOrgId, orgTradeName, defaultCurrency);

        return Flux.fromIterable(seeds)
                .flatMap(account -> accountRepository.existsByCode(tenantId, account.getCode())
                        .flatMap(exists -> {
                            if (Boolean.TRUE.equals(exists)) {
                                log.debug("Account {} already exists for org={}, skipping", account.getCode(), freelancerOrgId);
                                return accountRepository.findByCode(tenantId, account.getCode());
                            }
                            return accountRepository.save(account)
                                    .doOnSuccess(a -> log.debug("Created FreelancerOrg account: {} ({})", a.getCode(), a.getName()));
                        }));
    }

    /**
     * Returns all OHADA accounts owned by a specific FreelancerOrg ().
     */
    public reactor.core.publisher.Flux<Account> findAccountsByOwnerOrg(UUID tenantId, String freelancerOrgId) {
        return accountRepository.findByOwnerOrgId(tenantId, freelancerOrgId);
    }

}