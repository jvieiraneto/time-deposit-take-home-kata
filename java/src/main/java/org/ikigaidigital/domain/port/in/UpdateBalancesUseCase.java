package org.ikigaidigital.domain.port.in;

/** Applies one month of interest to the balance of every time deposit. */
public interface UpdateBalancesUseCase {

    void updateAllBalances();
}
