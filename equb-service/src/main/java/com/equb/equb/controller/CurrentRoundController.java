package com.equb.equb.controller;

import com.equb.equb.dto.CurrentRoundStatusResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.service.CurrentRoundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Current round")
@RequestMapping("/api/equbs/{id}/rounds/current")
public class CurrentRoundController {

    private final CurrentRoundService currentRoundService;

    public CurrentRoundController(CurrentRoundService currentRoundService) {
        this.currentRoundService = currentRoundService;
    }

    @Operation(summary = "Pay out the current round",
            description = "ADMIN only. First asks payment-service whether every member has a confirmed payment.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "A payment is missing, the round is already paid out, or the equb is not ACTIVE")
    @ApiResponse(responseCode = "503", description = "payment-service is not available, so nothing was paid out")
    @PostMapping("/payout")
    @PreAuthorize("hasRole('ADMIN')")
    public RoundResponse payOut(@PathVariable Long id) {
        return currentRoundService.payOut(id);
    }

    // Everyone who is not an ADMIN must be a member, and does not see the other members.
    @Operation(summary = "Show who has paid in the current round",
            description = "An ADMIN sees each member. A member sees the count and their own status.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "You are not a member of this equb")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "The equb has not started")
    @ApiResponse(responseCode = "503", description = "payment-service is not available")
    @GetMapping("/status")
    public CurrentRoundStatusResponse status(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"))
                ? currentRoundService.statusForAdmin(id)
                : currentRoundService.statusForMember(id, Long.valueOf(jwt.getSubject()));
    }
}
