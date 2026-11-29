package org.ikigaidigital.adapter.in.web.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WithdrawalResponse(int id, BigDecimal amount, LocalDate date) {
}
