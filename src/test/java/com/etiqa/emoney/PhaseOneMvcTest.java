package com.etiqa.emoney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.authentication.repository.UserAccountRepository;
import com.etiqa.emoney.modules.authentication.service.DemoCodeDelivery;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.repository.ComplianceReportRepository;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.repository.InsurancePolicyRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutRepository;
import com.etiqa.emoney.modules.processing.repository.ApprovalRepository;
import com.etiqa.emoney.modules.wallet.repository.WalletRepository;
import com.etiqa.emoney.modules.wallet.repository.WalletTransactionRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

class PhaseOneMvcTest extends ApplicationTest {
    private static final String PASSWORD = "EtiqaDemo!26";
    private static final byte[] PDF = "%PDF-1.7\nFictional claim evidence\n%%EOF".getBytes(StandardCharsets.US_ASCII);

    private MockMvc mvc;
    @Autowired private UserAccountRepository users;
    @Autowired private InsurancePolicyRepository policies;
    @Autowired private PayoutRepository payouts;
    @Autowired private WalletRepository wallets;
    @Autowired private WalletTransactionRepository ledger;
    @Autowired private ApprovalRepository approvals;
    @Autowired private ComplianceReportRepository reports;

    private final DemoCodeDelivery delivery = mock(DemoCodeDelivery.class);

    @Override
    protected void configure(SpringApplicationBuilder builder) {
        builder.initializers(applicationContext -> ((GenericApplicationContext) applicationContext)
                .registerBean("testMailbox", DemoCodeDelivery.class, () -> delivery, bean -> bean.setPrimary(true)));
    }

    @BeforeEach
    void localMailbox() {
        if (mvc == null) {
            mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context)
                    .apply(SecurityMockMvcConfigurers.springSecurity()).build();
        }
        reset(delivery);
        when(delivery.isEnabled()).thenReturn(true);
    }

    @Test
    void loginNeedsCredentialsAndOneTimeCodeBeforeOpeningTheDashboard() throws Exception {
        mvc.perform(get("/dashboard")).andExpect(status().isFound()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Username")));
        MockHttpSession pending = credentials("alyssa");
        String pendingId = pending.getId();
        mvc.perform(get("/verify").session(pending)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Six-digit code")));
        mvc.perform(get("/dashboard").session(pending)).andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));
        MockHttpSession signedIn = confirm(pending, codeFor("alyssa"));
        assertThat(signedIn.getId()).isNotEqualTo(pendingId);
        mvc.perform(get("/").session(signedIn)).andExpect(redirectedUrl("/dashboard"));
        mvc.perform(get("/dashboard").session(signedIn)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome, Alyssa")));
        mvc.perform(post("/logout").session(signedIn).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"));
        assertThat(signedIn.isInvalid()).isTrue();
    }

    @Test
    void invalidPasswordIsRejectedAndCsrfIsRequired() throws Exception {
        mvc.perform(post("/login").param("username", "alyssa").param("password", PASSWORD))
                .andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).param("username", "alyssa").param("password", "incorrect"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", "The username or password is incorrect."));
    }

    @Test
    void repeatedCredentialAttemptsAreRateLimited() throws Exception {
        String unknown = "throttle-" + UUID.randomUUID();
        for (int i = 0; i < 12; i++) {
            mvc.perform(post("/login").with(csrf()).with(req -> {
                req.setRemoteAddr("192.0.2.15");
                return req;
            }).param("username", unknown).param("password", "incorrect"))
                    .andExpect(flash().attribute("error", "The username or password is incorrect."));
        }
        mvc.perform(post("/login").with(csrf()).param("username", unknown).param("password", "incorrect"))
                .andExpect(flash().attribute("error", "Too many sign-in attempts. Try again in five minutes."));
    }

    @Test
    void incorrectCodeConsumesTheChallengeAndReplayCannotSignIn() throws Exception {
        MockHttpSession pending = credentials("alyssa");
        String realCode = codeFor("alyssa");
        String wrongCode = realCode.equals("000000") ? "111111" : "000000";
        mvc.perform(post("/verify").session(pending).with(csrf()).param("code", wrongCode))
                .andExpect(redirectedUrl("/login")).andExpect(flash().attributeExists("error"));
        mvc.perform(post("/verify").session(pending).with(csrf()).param("code", realCode))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/wallet").session(pending)).andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void rolesCannotUseEachOthersDashboardsOrApproveRequests() throws Exception {
        MockHttpSession customer = login("alyssa");
        MockHttpSession finance = login("finance");
        mvc.perform(get("/processing").session(customer)).andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/denied"));
        mvc.perform(get("/compliance").session(customer)).andExpect(status().isForbidden());
        mvc.perform(post("/processing/PO-EXAMPLE/approve").session(customer).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/wallet").session(finance)).andExpect(status().isForbidden());
        mvc.perform(get("/").session(finance)).andExpect(redirectedUrl("/processing"));
        mvc.perform(get("/processing").session(finance)).andExpect(status().isOk());
    }

    @Test
    void invalidFormsAndForeignPoliciesAreRejected() throws Exception {
        MockHttpSession customer = login("alyssa");
        long ownPolicy = policy("alyssa");
        mvc.perform(get("/payouts/new").session(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Insurance or takaful policy")));
        mvc.perform(multipart("/payouts").session(customer).with(csrf())
                    .param("policyId", Long.toString(ownPolicy)).param("type", "REFUND")
                    .param("amount", "-1").param("externalReference", "").param("details", ""))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("payoutForm",
                        "amount", "externalReference", "details"));
        mvc.perform(multipart("/payouts").session(customer).with(csrf())
                    .param("policyId", Long.toString(policy("imran"))).param("type", "REFUND")
                    .param("amount", "30.00").param("externalReference", "FOREIGN").param("details", "Example"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("from your own account")));
        mvc.perform(multipart("/payouts").session(customer).with(csrf())
                    .param("policyId", Long.toString(ownPolicy)).param("type", "REWARD")
                    .param("amount", "30.00").param("externalReference", "REWARD").param("details", "Example"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Confirm your surplus or reward")));
    }

    @Test
    void missingEvidenceAndDisguisedFilesAreRejected() throws Exception {
        MockHttpSession customer = login("alyssa");
        mvc.perform(multipart("/payouts").session(customer).with(csrf())
                    .param("policyId", Long.toString(policy("alyssa"))).param("type", "CLAIM")
                    .param("amount", "32.50").param("externalReference", "NO-EVIDENCE").param("details", "Example"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Attach a supporting document")));
        var invalid = new MockMultipartFile("evidence", "evidence.pdf", "application/pdf",
                "<html>Not a PDF</html>".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/payouts").file(invalid).session(customer).with(csrf())
                    .param("policyId", Long.toString(policy("alyssa"))).param("type", "CLAIM")
                    .param("amount", "32.50").param("externalReference", "INVALID-EVIDENCE").param("details", "Example"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("whose contents match")));
    }

    @Test
    void approvedClaimCompletesAfterScreeningAndCreditsExactlyOnce() throws Exception {
        MockHttpSession customer = login("alyssa");
        MockHttpSession other = login("imran");
        MockHttpSession finance = login("finance");
        long customerId = account("alyssa").getId();
        BigDecimal balanceBefore = wallets.findByCustomerId(customerId).orElseThrow().getBalance();
        String requestedReference = "CLAIM-" + UUID.randomUUID();
        var file = new MockMultipartFile("evidence", "fictional-claim.pdf", "application/pdf", PDF);
        String detail = mvc.perform(multipart("/payouts").file(file).session(customer).with(csrf())
                    .param("policyId", Long.toString(policy("alyssa"))).param("type", "CLAIM")
                    .param("amount", "325.40").param("externalReference", requestedReference)
                    .param("details", "Fictional supporting information"))
                .andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl();
        String reference = detail.substring(detail.lastIndexOf('/') + 1);
        String review = "/processing/" + reference;
        mvc.perform(get("/payouts").session(customer).param("q", requestedReference)).andExpect(status().isOk())
                .andExpect(content().string(containsString(requestedReference)));
        mvc.perform(get(detail).session(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Status timeline")));
        mvc.perform(get(detail).session(other)).andExpect(status().isNotFound());
        mvc.perform(get(detail + "/evidence").session(other)).andExpect(status().isNotFound());
        mvc.perform(get(review + "/evidence").session(finance)).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment;")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PDF));
        mvc.perform(post(review + "/approve").session(finance).with(csrf()))
                .andExpect(flash().attribute("error", "Only verified requests awaiting approval can be approved."));
        mvc.perform(post(review + "/verify").session(finance).with(csrf()).param("reviewed", "true"))
                .andExpect(redirectedUrl(review)).andExpect(flash().attributeExists("notice"));
        mvc.perform(get("/compliance").session(finance)).andExpect(status().isOk())
                .andExpect(content().string(containsString(requestedReference)));
        mvc.perform(get("/compliance/" + reference).session(finance)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Screening pending")));
        assertThat(wallets.findByCustomerId(customerId).orElseThrow().getBalance()).isEqualByComparingTo(balanceBefore);
        mvc.perform(post(review + "/approve").session(finance).with(csrf()))
                .andExpect(redirectedUrl(review)).andExpect(flash().attributeExists("notice"));
        mvc.perform(post(review + "/approve").session(finance).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        var payout = payouts.findByReference(reference).orElseThrow();
        assertThat(payout.getStatus()).isEqualTo(PayoutStatus.COMPLETED);
        assertThat(payout.getPaymentReference()).startsWith("SIM-");
        assertThat(reports.findByPayoutReference(reference).orElseThrow().getOutcome()).isEqualTo(ScreeningOutcome.COMPLIANT);
        assertThat(approvals.findByPayoutId(payout.getId())).isPresent();
        assertThat(wallets.findByCustomerId(customerId).orElseThrow().getBalance())
                .isEqualByComparingTo(balanceBefore.add(new BigDecimal("325.40")));
        var transaction = ledger.findByPayoutId(payout.getId()).orElseThrow();
        mvc.perform(get("/wallet").session(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString(transaction.getReference())));
        mvc.perform(get("/wallet/transactions/" + transaction.getReference()).session(customer)).andExpect(status().isOk());
        mvc.perform(get("/wallet/transactions/" + transaction.getReference()).session(other)).andExpect(status().isNotFound());
        mvc.perform(get(review).session(finance)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Staff audit trail")));
        mvc.perform(get(detail).session(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Payment received")));
    }

    @Test
    void aSanctionedRequestGetsAReportAndCannotBePaid() throws Exception {
        MockHttpSession finance = login("finance");
        MockHttpSession customer = login("imran");
        long customerId = account("imran").getId();
        String detail = mvc.perform(multipart("/payouts").session(customer).with(csrf())
                    .param("policyId", Long.toString(policy("imran"))).param("type", "REFUND")
                    .param("amount", "75.00").param("externalReference", "RISK-" + UUID.randomUUID())
                    .param("details", "Fictional test"))
                .andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl();
        var waiting = payouts.findByReference(detail.substring(detail.lastIndexOf('/') + 1)).orElseThrow();
        String review = "/processing/" + waiting.getReference();
        mvc.perform(post(review + "/verify").session(finance).with(csrf()).param("reviewed", "true"))
                .andExpect(flash().attributeExists("notice"));
        mvc.perform(post(review + "/approve").session(finance).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        assertThat(payouts.findById(waiting.getId()).orElseThrow().getStatus()).isEqualTo(PayoutStatus.HIGH_RISK);
        assertThat(approvals.findByPayoutId(waiting.getId())).isEmpty();
        assertThat(ledger.findByPayoutId(waiting.getId())).isEmpty();
        assertThat(wallets.findByCustomerId(customerId).orElseThrow().getBalance()).isEqualByComparingTo("0");
        mvc.perform(get("/compliance/" + waiting.getReference()).session(finance)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Matches the fictional sanctions list")));
    }

    private MockHttpSession login(String username) throws Exception {
        MockHttpSession session = credentials(username);
        return confirm(session, codeFor(username));
    }

    private MockHttpSession credentials(String username) throws Exception {
        MvcResult credentials = mvc.perform(post("/login").with(csrf())
                    .param("username", username).param("password", PASSWORD))
                .andExpect(redirectedUrl("/verify")).andReturn();
        return (MockHttpSession) credentials.getRequest().getSession(false);
    }

    private String codeFor(String username) {
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(delivery).send(eq(username + "@demo.example"), code.capture());
        return code.getValue();
    }

    private MockHttpSession confirm(MockHttpSession pending, String code) throws Exception {
        MvcResult response = mvc.perform(post("/verify").session(pending).with(csrf()).param("code", code))
                .andExpect(redirectedUrl("/")).andReturn();
        return (MockHttpSession) response.getRequest().getSession(false);
    }

    private long policy(String username) {
        return policies.findByCustomerIdAndActiveTrueOrderByPolicyNumber(account(username).getId()).getFirst().getId();
    }

    private UserAccount account(String username) {
        return users.findByUsername(username).orElseThrow();
    }
}
