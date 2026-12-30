package com.TrackFlow.payment.controllers;

import com.TrackFlow.payment.dtos.response.CashStatisticsResponse;
import com.TrackFlow.payment.services.CashStatisticsService;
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

@Tag(name = "Admin Cash", description = "Cash of all the agencies, reserved for the admin")
@RestController
@RequestMapping("/v1/api/payment/admin/statistics")
@RequiredArgsConstructor
public class AdminCashController {

    private final CashStatisticsService cashStatisticsService;

    @Operation(
            summary = "Get the cash of a period",
            description = "All the cash types, also what the drivers collect at home. The total is what was received "
                    + "minus what was given back. Only the agencies with a movement are listed."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Totals of the period and of each agency"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid day, first day after the last one, "
                    + "last day in the future, or more than 31 days", content = @Content)
    })
    @GetMapping
    public CashStatisticsResponse getStatistics(
            @Parameter(description = "First day in Morocco", example = "2026-12-17")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day in Morocco, included", example = "2026-12-23")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return cashStatisticsService.get(from, to);
    }
}
