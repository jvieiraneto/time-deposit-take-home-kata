package org.ikigaidigital.domain.port.in;

import java.util.List;
import org.ikigaidigital.domain.model.TimeDepositDetails;

/** Retrieves every time deposit with its withdrawals. */
public interface RetrieveTimeDepositsUseCase {

    List<TimeDepositDetails> retrieveAll();
}
