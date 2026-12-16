package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.PlanImportBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlanImportBatchRepository extends JpaRepository<PlanImportBatch, Long> {
    Optional<PlanImportBatch> findByIdAndCompanyId(Long id, UUID companyId);
    Optional<PlanImportBatch> findFirstByFileSha256AndCompanyIdOrderByIdDesc(String fileSha256, UUID companyId);
}
