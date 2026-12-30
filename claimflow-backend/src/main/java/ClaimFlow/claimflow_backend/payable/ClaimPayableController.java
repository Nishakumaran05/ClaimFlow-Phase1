package ClaimFlow.claimflow_backend.payable;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimPayableController {
    private final ClaimPayableService service;

    public ClaimPayableController(ClaimPayableService service) {
        this.service = service;
    }

    @GetMapping("/{id}/payable")
    public PayableCalculator.Result calculate(@PathVariable("id") long id,
            @AuthenticationPrincipal ClaimFlowUserPrincipal actor) {
        return service.calculate(id, actor);
    }
}
