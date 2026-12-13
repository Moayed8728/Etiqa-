package com.etiqa.emoney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.etiqa.emoney.exception.SettlementException;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.model.Role;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.authentication.repository.UserAccountRepository;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.repository.ComplianceReportRepository;
import com.etiqa.emoney.modules.payout.model.InsurancePolicy;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.model.PayoutType;
import com.etiqa.emoney.modules.payout.repository.InsurancePolicyRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutHistoryRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutRepository;
import com.etiqa.emoney.modules.processing.repository.ApprovalRepository;
import com.etiqa.emoney.modules.processing.service.ApprovalService;
import com.etiqa.emoney.modules.wallet.model.Wallet;
import com.etiqa.emoney.modules.wallet.repository.WalletRepository;
import com.etiqa.emoney.modules.wallet.repository.WalletTransactionRepository;
import com.etiqa.emoney.modules.wallet.service.WalletService;
import com.etiqa.emoney.security.AccountPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;

class DatabaseWorkflowTest extends ApplicationTest {
    @Autowired private UserAccountRepository users;
    @Autowired private InsurancePolicyRepository policies;
    @Autowired private PayoutRepository payouts;
    @Autowired private PayoutHistoryRepository history;
    @Autowired private WalletRepository wallets;
    @Autowired private WalletTransactionRepository ledger;
    @Autowired private WalletService walletService;
    @Autowired private ApprovalService workflow;
    @Autowired private ApprovalRepository approvals;
    @Autowired private ComplianceReportRepository reports;
    @Autowired private TransactionTemplate transactions;

    @Test
    void walletFailureRollsBackApprovalScreeningAndCompletion() {
        var customer = customer(false);
        var payout = verifiedRequest(customer, "190.00");
        var finance = finance();
        assertThatThrownBy(() -> asFinance(finance, () -> workflow.approve(payout.getReference(), finance.getId())))
                .isInstanceOf(SettlementException.class);
        assertThat(payouts.findById(payout.getId()).orElseThrow().getStatus()).isEqualTo(PayoutStatus.VERIFIED);
        assertThat(payouts.findById(payout.getId()).orElseThrow().getPaymentReference()).isNull();
        assertThat(ledger.findByPayoutId(payout.getId())).isEmpty();
        assertThat(approvals.findByPayoutId(payout.getId())).isEmpty();
        assertThat(reports.findByPayoutReference(payout.getReference())).isEmpty();
        assertThat(history.findByPayoutIdOrderByIdAsc(payout.getId())).isEmpty();

        wallets.save(new Wallet(customer));
        asFinance(finance, () -> workflow.approve(payout.getReference(), finance.getId()));
        var firstCredit = ledger.findByPayoutId(payout.getId()).orElseThrow().getReference();
        transactions.executeWithoutResult(tx -> {
            var completed = payouts.lockByReference(payout.getReference()).orElseThrow();
            assertThat(walletService.creditCompletedPayout(completed, finance).getReference()).isEqualTo(firstCredit);
        });
        assertThat(wallets.findByCustomerId(customer.getId()).orElseThrow().getBalance()).isEqualByComparingTo("190.00");
    }

    @Test
    void unconfirmedPayoutCannotCreditWallet() {
        UserAccount customer = customer(true);
        var payout = verifiedRequest(customer, "75.00");
        assertThatThrownBy(() -> transactions.executeWithoutResult(tx ->
                walletService.creditCompletedPayout(payout, finance()))).isInstanceOf(WorkflowException.class);
        assertThat(ledger.findByPayoutId(payout.getId())).isEmpty();
        assertThat(wallets.findByCustomerId(customer.getId()).orElseThrow().getBalance()).isEqualByComparingTo("0");
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "ETIQA_TEST_DB_URL", matches = "jdbc:mysql:.*")
    void simultaneousApprovalOfTheSameRequestCreatesOneCreditOnMysql() throws Exception {
        UserAccount customer = customer(true);
        PayoutRequest payout = verifiedRequest(customer, "950.00");
        UserAccount reviewer = finance();
        Callable<String> approve = () -> {
            try {
                return asFinance(reviewer, () -> workflow.approve(payout.getReference(), reviewer.getId())).name();
            } catch (WorkflowException alreadyDecided) {
                return "ALREADY_DECIDED";
            }
        };
        assertThat(race(approve, approve)).containsExactlyInAnyOrder("COMPLIANT", "ALREADY_DECIDED");
        assertThat(wallets.findByCustomerId(customer.getId()).orElseThrow().getBalance()).isEqualByComparingTo("950.00");
        assertThat(ledger.findByPayoutId(payout.getId())).isPresent();
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "ETIQA_TEST_DB_URL", matches = "jdbc:mysql:.*")
    void concurrentRequestsForSameCustomerCannotBothPassDailyLimitOnMysql() throws Exception {
        UserAccount customer = customer(true);
        PayoutRequest first = verifiedRequest(customer, "5500.00");
        PayoutRequest second = verifiedRequest(customer, "5500.00");
        UserAccount reviewer = finance();
        assertThat(race(
                () -> asFinance(reviewer, () -> workflow.approve(first.getReference(), reviewer.getId())),
                () -> asFinance(reviewer, () -> workflow.approve(second.getReference(), reviewer.getId()))))
                .containsExactlyInAnyOrder(ScreeningOutcome.COMPLIANT, ScreeningOutcome.HIGH_RISK);
        assertThat(wallets.findByCustomerId(customer.getId()).orElseThrow().getBalance()).isEqualByComparingTo("5500.00");
    }

    private UserAccount customer(boolean withWallet) {
        String username = "test-" + UUID.randomUUID();
        var customer = users.save(new UserAccount(username, username + "@demo.example",
                "Database Test Customer", finance().getPasswordHash(), Role.CUSTOMER));
        if (withWallet) {
            wallets.save(new Wallet(customer));
        }
        return customer;
    }

    private PayoutRequest verifiedRequest(UserAccount customer, String amount) {
        var policy = policies.save(new InsurancePolicy(customer, "T-" + UUID.randomUUID(), "Demo protection", true));
        var payout = new PayoutRequest(customer, policy, PayoutType.REFUND, new BigDecimal(amount),
                "BANK-TEST", "Fictional concurrency test request");
        payout.transitionTo(PayoutStatus.VERIFIED);
        return payouts.save(payout);
    }

    private UserAccount finance() {
        return users.findByUsername("finance").orElseThrow();
    }

    private static <T> T asFinance(UserAccount reviewer, Supplier<T> action) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(new AccountPrincipal(reviewer),
                null, List.of(new SimpleGrantedAuthority("ROLE_FINANCE"))));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static <T> List<T> race(Callable<T> left, Callable<T> right) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> joinRace(ready, left));
            var second = executor.submit(() -> joinRace(ready, right));
            return List.of(first.get(12, TimeUnit.SECONDS), second.get(12, TimeUnit.SECONDS));
        }
    }

    private static <T> T joinRace(CountDownLatch ready, Callable<T> action) throws Exception {
        ready.countDown();
        if (!ready.await(3, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Both approval calls did not start");
        }
        return action.call();
    }
}
