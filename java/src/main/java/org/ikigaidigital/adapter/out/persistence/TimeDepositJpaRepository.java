package org.ikigaidigital.adapter.out.persistence;

import java.util.List;
import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface TimeDepositJpaRepository extends Repository<TimeDepositEntity, Integer> {

    // Fetches the withdrawals in the same query: loading every deposit costs one query, not one per deposit.
    @Query("select d from TimeDepositEntity d left join fetch d.withdrawals w order by d.id, w.id")
    List<TimeDepositEntity> findAllWithWithdrawals();

    List<TimeDepositEntity> findAllById(Iterable<Integer> ids);
}
