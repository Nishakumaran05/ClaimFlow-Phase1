package ClaimFlow.claimflow_backend.controller;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import ClaimFlow.claimflow_backend.claims.ClaimRegistrationService;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/claims")
public class ClaimRegistrationController {
    public record Request(long branchId, long planId, LocalDate faultDate, String claimType,
                          String faultType, String faultDescription) {}
    private final ClaimRegistrationService service;
    public ClaimRegistrationController(ClaimRegistrationService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<ClaimRegistrationService.RegistrationResult> register(
            @AuthenticationPrincipal ClaimFlowUserPrincipal actor, @RequestBody Request request) {
        if (actor == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Claim details are required");
        try {
            var result = service.registerWithType(actor.companyId(), request.branchId(), actor.userId(),
                    request.planId(), request.faultDate(), request.claimType(), request.faultType(), request.faultDescription());
            HttpStatus status = switch (result.decision()) {
                case PASS -> HttpStatus.CREATED;
                case HOLD -> HttpStatus.ACCEPTED;
                case REFUSE -> HttpStatus.UNPROCESSABLE_ENTITY;
            };
            return ResponseEntity.status(status).body(result);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }
}
