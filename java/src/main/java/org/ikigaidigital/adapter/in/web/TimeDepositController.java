package org.ikigaidigital.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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

/** The REST adapter: the API's two endpoints, which call only the input ports. */
@RestController
@RequestMapping("/time-deposits")
@Tag(name = "Time deposits")
class TimeDepositController {

    private final RetrieveTimeDepositsUseCase retrieveTimeDeposits;
    private final UpdateBalancesUseCase updateBalances;

    TimeDepositController(RetrieveTimeDepositsUseCase retrieveTimeDeposits, UpdateBalancesUseCase updateBalances) {
        this.retrieveTimeDeposits = retrieveTimeDeposits;
        this.updateBalances = updateBalances;
    }

    // Assumption: the README asks for all time deposits, so the list is not paginated.
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Retrieve all time deposits",
            description = "Every time deposit with its withdrawals, ordered by id.")
    @ApiResponse(responseCode = "200", description = "All time deposits")
    ResponseEntity<List<TimeDepositResponse>> retrieveAll() {
        return ResponseEntity.ok(retrieveTimeDeposits.retrieveAll().stream()
                .map(TimeDepositRestMapper::toResponse)
                .toList());
    }

    // POST, not PUT: each call applies one more month of interest, so repeating it changes the result.
    @PostMapping("/balance-updates")
    @Operation(
            summary = "Update the balances of all time deposits",
            description = "Applies one month of interest to every time deposit, a twelfth of its plan's yearly "
                    + "rate: basic 1%, student 3% (none after one year), premium 5% (from day 46). No plan earns "
                    + "interest in the first 30 days, and other plans earn none. Interest is rounded to cents. Each "
                    + "call applies another month; days do not change.")
    @ApiResponse(responseCode = "204", description = "Balances updated")
    ResponseEntity<Void> updateAllBalances() {
        updateBalances.updateAllBalances();
        return ResponseEntity.noContent().build();
    }
}
