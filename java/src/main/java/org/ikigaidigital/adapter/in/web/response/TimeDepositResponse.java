package org.ikigaidigital.adapter.in.web.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "A time deposit with its withdrawals")
public record TimeDepositResponse(
        @Schema(description = "Time deposit id", example = "2")
        int id,

        @Schema(description = "basic, student or premium; other plans earn no interest", example = "basic")
        String planType,

        @Schema(description = "Current balance", example = "1000.83")
        BigDecimal balance,

        @Schema(description = "Days since the deposit was opened", example = "31")
        int days,

        @Schema(description = "Withdrawals from this deposit, ordered by id")
        List<WithdrawalResponse> withdrawals) {
}
