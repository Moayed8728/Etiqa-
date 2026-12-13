package com.etiqa.emoney.modules.payout.dto;

import com.etiqa.emoney.modules.payout.model.PayoutType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import org.springframework.web.multipart.MultipartFile;

public record PayoutForm(
        @NotNull(message = "Choose a policy.") Long policyId,
        @NotNull(message = "Choose a payout type.") PayoutType type,
        @NotNull(message = "Enter the requested amount.")
        @DecimalMin(value = "0.01", message = "Enter an amount of at least RM 0.01.")
        @Digits(integer = 13, fraction = 2, message = "Use no more than two decimal places.")
        BigDecimal amount,
        @NotBlank(message = "Enter the reference for this payout.")
        @Size(max = 80, message = "Use at most 80 characters.")
        String externalReference,
        @NotBlank(message = "Describe the payout you are requesting.")
        @Size(max = 500, message = "Use at most 500 characters.")
        String details,
        Boolean rewardConfirmed,
        MultipartFile evidence) {
}
