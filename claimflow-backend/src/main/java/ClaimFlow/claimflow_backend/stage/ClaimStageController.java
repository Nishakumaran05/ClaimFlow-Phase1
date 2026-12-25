package ClaimFlow.claimflow_backend.stage;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimStageController {
    private final ClaimStageService service;

    public ClaimStageController(ClaimStageService service) {
        this.service = service;
    }

    @PostMapping("/{id}/stage")
    public ClaimStageService.MoveResult move(@PathVariable("id") long id,
            @AuthenticationPrincipal ClaimFlowUserPrincipal actor,
            @RequestBody ClaimStageService.MoveRequest request) {
        return service.move(id, actor, request);
    }
}
