package com.etiqa.emoney.modules.wallet.service;

import com.etiqa.emoney.common.AuditEvent;
import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.exception.NotFoundException;
import com.etiqa.emoney.exception.SettlementException;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.wallet.model.Wallet;
import com.etiqa.emoney.modules.wallet.model.WalletTransaction;
import com.etiqa.emoney.modules.wallet.repository.WalletRepository;
import com.etiqa.emoney.modules.wallet.repository.WalletTransactionRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WalletService {
    private final WalletRepository wallets;
    private final WalletTransactionRepository transactions;
    private final AuditRepository audit;

    public WalletService(WalletRepository wallets, WalletTransactionRepository transactions, AuditRepository audit) {
        this.wallets = wallets;
        this.transactions = transactions;
        this.audit = audit;
    }

    public Optional<Wallet> balance(long customerId) {
        return wallets.findByCustomerId(customerId);
    }

    public List<WalletTransaction> history(long customerId) {
        return transactions.findByWalletCustomerIdOrderByCreatedAtDescIdDesc(customerId);
    }

    public WalletTransaction transaction(String reference, long customerId) {
        return transactions.findByReferenceAndWalletCustomerId(reference, customerId)
                .orElseThrow(NotFoundException::new);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public WalletTransaction creditCompletedPayout(PayoutRequest payout, UserAccount actor) {
        if (payout.getStatus() != PayoutStatus.COMPLETED || payout.getPaymentReference() == null) {
            throw new WorkflowException("The payout must be confirmed before it can credit the wallet.");
        }
        Wallet wallet = wallets.lockByCustomerId(payout.getCustomer().getId())
                .orElseThrow(() -> new SettlementException("The customer's wallet is unavailable."));
        Optional<WalletTransaction> existing = transactions.findByPayoutId(payout.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        wallet.credit(payout.getAmount());
        WalletTransaction transaction = transactions.save(new WalletTransaction(wallet, payout));
        audit.save(new AuditEvent(payout, actor, "WALLET_CREDIT",
                "Wallet transaction " + transaction.getReference() + " credited RM " + payout.getAmount()
                        + " to customer #" + payout.getCustomer().getId() + "."));
        return transaction;
    }
}
