package com.etiqa.emoney.modules.payout.dto;

import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatusEvent;
import java.util.List;

public record PayoutDetail(PayoutRequest payout, List<PayoutStatusEvent> events, String filename) {
}
