package org.ikigaidigital.adapter.in.web.response;

import java.math.BigDecimal;
import java.util.List;

public record TimeDepositResponse(
        int id, String planType, BigDecimal balance, int days, List<WithdrawalResponse> withdrawals) {
}
