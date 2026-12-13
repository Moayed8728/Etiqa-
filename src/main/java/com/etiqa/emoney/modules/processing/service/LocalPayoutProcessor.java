package com.etiqa.emoney.modules.processing.service;

import com.etiqa.emoney.common.References;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import org.springframework.stereotype.Component;

@Component
public class LocalPayoutProcessor {
    public String confirm(PayoutRequest payout) {
        if (payout.getStatus() != PayoutStatus.PROCESSING) {
            throw new WorkflowException("Only a processing payout can be confirmed.");
        }
        return References.next("SIM");
    }
}
