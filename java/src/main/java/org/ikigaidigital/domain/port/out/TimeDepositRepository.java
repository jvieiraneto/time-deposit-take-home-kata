package org.ikigaidigital.domain.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.ikigaidigital.domain.model.TimeDepositDetails;

/** Where time deposits are stored. */
public interface TimeDepositRepository {

    /** Every time deposit with its withdrawals, ordered by id. */
    List<TimeDepositDetails> findAll();

    /** Sets the balance of each time deposit in {@code balancesById}, keyed by its id. */
    void updateBalances(Map<Integer, BigDecimal> balancesById);
}
