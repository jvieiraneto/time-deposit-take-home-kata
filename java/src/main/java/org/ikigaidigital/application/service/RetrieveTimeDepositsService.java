package org.ikigaidigital.application.service;

import java.util.List;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.domain.port.out.TimeDepositRepository;
import org.springframework.stereotype.Service;

/** The read use case: every time deposit with its withdrawals, as the repository stores them. */
@Service
public class RetrieveTimeDepositsService implements RetrieveTimeDepositsUseCase {

    private final TimeDepositRepository repository;

    public RetrieveTimeDepositsService(TimeDepositRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<TimeDepositDetails> retrieveAll() {
        return repository.findAll();
    }
}
