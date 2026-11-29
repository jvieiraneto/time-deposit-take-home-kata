package org.ikigaidigital.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.ikigaidigital.adapter.out.persistence.mapper.TimeDepositEntityMapper;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.port.out.TimeDepositRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The persistence adapter: implements the repository port with JPA, loading deposits and withdrawals in one query
 * and writing balances in JDBC batches.
 */
@Component
class TimeDepositPersistenceAdapter implements TimeDepositRepository {

    private final TimeDepositJpaRepository repository;

    TimeDepositPersistenceAdapter(TimeDepositJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<TimeDepositDetails> findAll() {
        return repository.findAllWithWithdrawals().stream()
                .map(TimeDepositEntityMapper::toDomain)
                .toList();
    }

    // Changing the loaded entities is enough: Hibernate writes them when the transaction commits, in JDBC batches
    // (hibernate.jdbc.batch_size). Joins the caller's transaction, or opens one so the change is never lost.
    @Override
    @Transactional
    public void updateBalances(Map<Integer, BigDecimal> balancesById) {
        repository.findAllById(balancesById.keySet())
                .forEach(deposit -> deposit.setBalance(balancesById.get(deposit.getId())));
    }
}
