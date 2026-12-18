package ClaimFlow.claimflow_backend.web;

import ClaimFlow.claimflow_backend.domain.Claim;
import ClaimFlow.claimflow_backend.domain.Plan;
import ClaimFlow.claimflow_backend.domain.PlanImportBatch;
import ClaimFlow.claimflow_backend.domain.User;
import ClaimFlow.claimflow_backend.repository.ClaimRepository;
import ClaimFlow.claimflow_backend.repository.PlanRepository;
import ClaimFlow.claimflow_backend.repository.UserRepository;
import ClaimFlow.claimflow_backend.service.PlanCsvLoaderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ClaimFlowController {

    private final PlanCsvLoaderService planCsvLoaderService;
    private final PlanRepository planRepository;
    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "claimflow-backend");
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(Authentication authentication) {
        User user = userRepository.findFirstByUsernameAndIsActiveTrue(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return Map.of(
                "id", user.getId(),
                "companyId", user.getCompanyId().toString(),
                "username", user.getUsername(),
                "fullName", user.getFullName(),
                "role", user.getRole().getCode()
        );
    }

    @PostMapping("/plans/import")
    public ResponseEntity<Map<String, Object>> importPlans(
            @RequestHeader("X-Company-Id") UUID companyId,
            @RequestParam("file") MultipartFile file) throws IOException {

        PlanImportBatch batch = planCsvLoaderService.importCsv(
                companyId,
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "plans.csv",
                file.getBytes(),
                null);

        return ResponseEntity.ok(Map.of(
                "batchId", batch.getId(),
                "status", batch.getStatus(),
                "totalRows", batch.getTotalRows(),
                "loadedAsIs", batch.getLoadedAsIsCount(),
                "loadedWithCorrection", batch.getLoadedWithCorrectionCount(),
                "skipped", batch.getSkippedCount()
        ));
    }

    @GetMapping("/plans/{id}")
    public Map<String, Object> getPlan(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable Long id) {

        Plan plan = planRepository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
        return Map.of(
                "id", plan.getId(),
                "companyId", plan.getCompanyId().toString(),
                "planNo", plan.getPlanNo(),
                "category", plan.getCategory(),
                "planType", plan.getPlanType(),
                "coverageStartDate", plan.getCoverageStartDate().toString(),
                "coverageEndDate", plan.getCoverageEndDate().toString(),
                "status", plan.getStatus()
        );
    }

    @GetMapping("/claims/{id}")
    public Map<String, Object> getClaim(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable Long id) {

        Claim claim = claimRepository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found"));
        return Map.of(
                "id", claim.getId(),
                "companyId", claim.getCompanyId().toString(),
                "claimNumber", claim.getClaimNumber(),
                "currentStage", claim.getCurrentStage(),
                "faultType", claim.getFaultType(),
                "dateOfFault", claim.getDateOfFault().toString()
        );
    }
}
