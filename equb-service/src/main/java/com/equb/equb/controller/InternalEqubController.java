package com.equb.equb.controller;

import com.equb.equb.dto.CurrentRoundResponse;
import com.equb.equb.service.EqubService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Only other services call these paths. The Gateway has no route for /internal, but a token is still needed.
// @Hidden keeps them out of the API docs.
@Hidden
@RestController
@RequestMapping("/internal/equbs")
public class InternalEqubController {

    private final EqubService equbService;

    public InternalEqubController(EqubService equbService) {
        this.equbService = equbService;
    }

    @GetMapping("/{id}/current-round")
    public CurrentRoundResponse currentRound(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return equbService.findCurrentRound(id, Long.valueOf(jwt.getSubject()));
    }
}
