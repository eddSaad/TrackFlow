package com.TrackFlow.payment.controllers;

import com.TrackFlow.payment.dtos.response.CashDayResponse;
import com.TrackFlow.payment.services.CashDayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Agent Cash", description = "Cash of an agency, reserved for its agents")
@RestController
@RequestMapping("/v1/api/payment/agent")
@RequiredArgsConstructor
public class AgentCashController {

    private final CashDayService cashDayService;

    @Operation(
            summary = "Get the cash of one day",
            description = "Always for the agency of the agent, latest movement first. An amount is always positive: "
                    + "SHIPMENT_PAID and RETURN_FEE are received, REFUND is given back. "
                    + "The cash that the drivers collect at home is not included."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movements and totals of the day"),
            @ApiResponse(responseCode = "400", description = "Invalid date, or date in the future", content = @Content),
            @ApiResponse(responseCode = "403", description = "No agency is assigned to the agent", content = @Content)
    })
    @GetMapping("/day")
    public CashDayResponse getDay(
            @Parameter(description = "Day in Morocco, today by default", example = "2026-12-25")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(description = "Only the movements of the agent")
            @RequestParam(defaultValue = "false") boolean onlyMine) {
        return cashDayService.get(date, onlyMine);
    }
}
