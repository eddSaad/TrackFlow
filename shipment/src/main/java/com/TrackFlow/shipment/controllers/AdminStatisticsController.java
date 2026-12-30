package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.response.StatisticsResponse;
import com.TrackFlow.shipment.statistics.StatisticsService;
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

@Tag(name = "Admin Statistics", description = "Numbers about the parcels, reserved for the admin")
@RestController
@RequestMapping("/v1/api/shipment/admin/statistics")
@RequiredArgsConstructor
public class AdminStatisticsController {

    private final StatisticsService statisticsService;

    @Operation(
            summary = "Get the statistics of a period",
            description = "New parcels in the city of their origin agency, deliveries in the city of their destination "
                    + "agency, and home delivery tries in their own city. All the days are listed, and only the "
                    + "cities with at least one number."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Total, days and cities"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid day, first day after the last one, "
                    + "last day in the future, or more than 31 days", content = @Content)
    })
    @GetMapping
    public StatisticsResponse getStatistics(
            @Parameter(description = "First day in Morocco", example = "2026-12-17")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day in Morocco, included", example = "2026-12-23")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return statisticsService.get(from, to);
    }
}
