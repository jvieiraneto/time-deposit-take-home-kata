package org.ikigaidigital.adapter.in.web.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "A withdrawal from a time deposit")
public record WithdrawalResponse(
        @Schema(description = "Withdrawal id", example = "1")
        int id,

        @Schema(description = "Amount withdrawn", example = "100.50")
        BigDecimal amount,

        @Schema(description = "Date of the withdrawal", example = "2026-10-01")
        LocalDate date) {
}
