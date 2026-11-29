package org.ikigaidigital.adapter.out.persistence.mapper;

import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.adapter.out.persistence.entity.WithdrawalEntity;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.model.Withdrawal;

/** Converts the stored entities into the domain read model. */
public final class TimeDepositEntityMapper {

    private TimeDepositEntityMapper() {
    }

    public static TimeDepositDetails toDomain(TimeDepositEntity deposit) {
        return new TimeDepositDetails(
                deposit.getId(),
                deposit.getPlanType(),
                deposit.getBalance(),
                deposit.getDays(),
                deposit.getWithdrawals().stream().map(TimeDepositEntityMapper::toDomain).toList());
    }

    private static Withdrawal toDomain(WithdrawalEntity withdrawal) {
        return new Withdrawal(withdrawal.getId(), withdrawal.getAmount(), withdrawal.getDate());
    }
}
