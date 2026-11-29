package org.ikigaidigital.adapter.in.web;

import java.util.List;
import org.ikigaidigital.adapter.in.web.mapper.TimeDepositRestMapper;
import org.ikigaidigital.adapter.in.web.response.TimeDepositResponse;
import org.ikigaidigital.domain.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.domain.port.in.UpdateBalancesUseCase;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/time-deposits")
class TimeDepositController {

    private final RetrieveTimeDepositsUseCase retrieveTimeDeposits;
    private final UpdateBalancesUseCase updateBalances;

    TimeDepositController(RetrieveTimeDepositsUseCase retrieveTimeDeposits, UpdateBalancesUseCase updateBalances) {
        this.retrieveTimeDeposits = retrieveTimeDeposits;
        this.updateBalances = updateBalances;
    }

    // Assumption: the README asks for all time deposits, so the list is not paginated.
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<List<TimeDepositResponse>> retrieveAll() {
        return ResponseEntity.ok(retrieveTimeDeposits.retrieveAll().stream()
                .map(TimeDepositRestMapper::toResponse)
                .toList());
    }

    // POST, not PUT: each call applies one more month of interest, so repeating it changes the result.
    @PostMapping("/balance-updates")
    ResponseEntity<Void> updateAllBalances() {
        updateBalances.updateAllBalances();
        return ResponseEntity.noContent().build();
    }
}
