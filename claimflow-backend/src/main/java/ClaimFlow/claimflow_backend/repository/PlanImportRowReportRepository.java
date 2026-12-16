package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.PlanImportRowReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlanImportRowReportRepository extends JpaRepository<PlanImportRowReport, Long> {
    List<PlanImportRowReport> findByBatchIdAndCompanyIdOrderByRowNumberAsc(Long batchId, UUID companyId);
}
