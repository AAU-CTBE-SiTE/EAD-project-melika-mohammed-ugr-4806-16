package com.equb.equb.controller;

import com.equb.equb.dto.CurrentRoundStatusResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.service.CurrentRoundService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equbs/{id}/rounds/current")
public class CurrentRoundController {

    private final CurrentRoundService currentRoundService;

    public CurrentRoundController(CurrentRoundService currentRoundService) {
        this.currentRoundService = currentRoundService;
    }

    @PostMapping("/payout")
    @PreAuthorize("hasRole('ADMIN')")
    public RoundResponse payOut(@PathVariable Long id) {
        return currentRoundService.payOut(id);
    }

    // Everyone who is not an ADMIN must be a member, and does not see the other members.
    @GetMapping("/status")
    public CurrentRoundStatusResponse status(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"))
                ? currentRoundService.statusForAdmin(id)
                : currentRoundService.statusForMember(id, Long.valueOf(jwt.getSubject()));
    }
}
