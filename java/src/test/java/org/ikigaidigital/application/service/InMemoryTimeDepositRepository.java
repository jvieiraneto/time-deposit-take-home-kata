package org.ikigaidigital.application.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.port.out.TimeDepositRepository;

/** The output port in memory, so the services are tested without a database and with the real calculator. */
class InMemoryTimeDepositRepository implements TimeDepositRepository {

    private final Map<Integer, TimeDepositDetails> depositsById = new TreeMap<>();

    static TimeDepositDetails deposit(int id, String planType, String balance, int days) {
        return new TimeDepositDetails(id, planType, new BigDecimal(balance), days, List.of());
    }

    void store(TimeDepositDetails... deposits) {
        for (TimeDepositDetails deposit : deposits) {
            depositsById.put(deposit.id(), deposit);
        }
    }

    BigDecimal balanceOf(int id) {
        return depositsById.get(id).balance();
    }

    @Override
    public List<TimeDepositDetails> findAll() {
        return List.copyOf(depositsById.values());
    }

    @Override
    public void updateBalances(Map<Integer, BigDecimal> balancesById) {
        balancesById.forEach((id, balance) -> {
            TimeDepositDetails deposit = depositsById.get(id);
            depositsById.put(id, new TimeDepositDetails(
                    id, deposit.planType(), balance, deposit.days(), deposit.withdrawals()));
        });
    }
}
