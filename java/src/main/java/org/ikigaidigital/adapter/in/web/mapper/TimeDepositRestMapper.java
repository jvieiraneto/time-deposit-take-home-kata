package org.ikigaidigital.adapter.in.web.mapper;

import org.ikigaidigital.adapter.in.web.response.TimeDepositResponse;
import org.ikigaidigital.adapter.in.web.response.WithdrawalResponse;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.model.Withdrawal;

/** Converts the domain read model into the API's response records. */
public final class TimeDepositRestMapper {

    private TimeDepositRestMapper() {
    }

    public static TimeDepositResponse toResponse(TimeDepositDetails deposit) {
        return new TimeDepositResponse(
                deposit.id(),
                deposit.planType(),
                deposit.balance(),
                deposit.days(),
                deposit.withdrawals().stream().map(TimeDepositRestMapper::toResponse).toList());
    }

    private static WithdrawalResponse toResponse(Withdrawal withdrawal) {
        return new WithdrawalResponse(withdrawal.id(), withdrawal.amount(), withdrawal.date());
    }
}
