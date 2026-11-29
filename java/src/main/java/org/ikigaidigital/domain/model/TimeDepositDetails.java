package org.ikigaidigital.domain.model;

import java.math.BigDecimal;
import java.util.List;

/** A time deposit with its withdrawals. A type of its own because the shared {@code TimeDeposit} cannot gain fields. */
public record TimeDepositDetails(int id, String planType, BigDecimal balance, int days, List<Withdrawal> withdrawals) {
}
