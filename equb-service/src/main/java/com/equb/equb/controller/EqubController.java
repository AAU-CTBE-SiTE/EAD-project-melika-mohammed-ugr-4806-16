package com.equb.equb.controller;

import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.MyEqubResponse;
import com.equb.equb.dto.PageResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.service.EqubService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equbs")
public class EqubController {

    private final EqubService equbService;

    public EqubController(EqubService equbService) {
        this.equbService = equbService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse create(@Valid @RequestBody CreateEqubRequest request, @AuthenticationPrincipal Jwt jwt) {
        return equbService.create(request, userId(jwt));
    }

    @PostMapping("/{id}/open")
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse open(@PathVariable Long id) {
        return equbService.open(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse cancel(@PathVariable Long id) {
        return equbService.cancel(id);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse start(@PathVariable Long id) {
        return equbService.start(id);
    }

    // There is no request body. The user comes from the token, so nobody can join as another person.
    @PostMapping("/{id}/join")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    public MemberResponse join(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return equbService.join(id, userId(jwt), jwt.getClaimAsString("username"));
    }

    // Spring prefers an exact path over a path with a variable, so "mine" never reaches /{id}.
    @GetMapping("/mine")
    public List<MyEqubResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return equbService.findMyEqubs(userId(jwt));
    }

    @GetMapping("/{id}/rounds")
    public List<RoundResponse> rounds(@PathVariable Long id) {
        return equbService.findRounds(id);
    }

    @GetMapping("/{id}")
    public EqubDetailResponse findOne(@PathVariable Long id) {
        return equbService.findEqub(id);
    }

    @GetMapping
    public PageResponse<EqubResponse> list(
            @RequestParam(required = false) EqubStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return equbService.findEqubs(status, page, size);
    }

    // auth-user-service puts the user id in the subject of the token.
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
