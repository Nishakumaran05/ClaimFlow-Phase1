package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.Plan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanRepository extends JpaRepository<Plan, Long> {
    Optional<Plan> findByIdAndCompanyId(Long id, UUID companyId);
    Optional<Plan> findByPlanNoAndCompanyId(String planNo, UUID companyId);
    List<Plan> findByMobileAndCompanyId(String mobile, UUID companyId);
    List<Plan> findBySerialNoAndCompanyId(String serialNo, UUID companyId);
}
