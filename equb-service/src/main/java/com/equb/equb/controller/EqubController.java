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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Equbs")
@RequestMapping("/api/equbs")
public class EqubController {

    private final EqubService equbService;

    public EqubController(EqubService equbService) {
        this.equbService = equbService;
    }

    @Operation(summary = "Create an equb",
            description = "ADMIN only. It starts as a DRAFT.")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "A field is not valid, or the member limit is too high")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse create(@Valid @RequestBody CreateEqubRequest request, @AuthenticationPrincipal Jwt jwt) {
        return equbService.create(request, userId(jwt));
    }

    @Operation(summary = "Open an equb, so members can join",
            description = "ADMIN only. Works only for a DRAFT.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "The equb is not a DRAFT")
    @PostMapping("/{id}/open")
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse open(@PathVariable Long id) {
        return equbService.open(id);
    }

    @Operation(summary = "Cancel an equb",
            description = "ADMIN only. Works only before the equb starts.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "The equb has already started or ended")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse cancel(@PathVariable Long id) {
        return equbService.cancel(id);
    }

    @Operation(summary = "Start an equb",
            description = "ADMIN only. Shuffles the payout order once and creates round 1.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "The equb is not OPEN or has fewer than 2 members")
    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('ADMIN')")
    public EqubResponse start(@PathVariable Long id) {
        return equbService.start(id);
    }

    // There is no request body. The user comes from the token, so nobody can join as another person.
    @Operation(summary = "Join an open equb",
            description = "USER only. The member is the logged-in user.")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only a USER can do this")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "The equb is not OPEN, is full, or you already joined it")
    @PostMapping("/{id}/join")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    public MemberResponse join(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return equbService.join(id, userId(jwt), jwt.getClaimAsString("username"));
    }

    // Spring prefers an exact path over a path with a variable, so "mine" never reaches /{id}.
    @Operation(summary = "List my equbs with my payout turn")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @GetMapping("/mine")
    public List<MyEqubResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return equbService.findMyEqubs(userId(jwt));
    }

    @Operation(summary = "List the rounds of an equb",
            description = "The list is empty until the equb starts.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @GetMapping("/{id}/rounds")
    public List<RoundResponse> rounds(@PathVariable Long id) {
        return equbService.findRounds(id);
    }

    @Operation(summary = "Show one equb with its members")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @GetMapping("/{id}")
    public EqubDetailResponse findOne(@PathVariable Long id) {
        return equbService.findEqub(id);
    }

    @Operation(summary = "List equbs",
            description = "The newest equb is first. Can be filtered by status. "
                    + "Each equb has its memberCount and its paidRounds.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "A filter or page value is not valid")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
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
