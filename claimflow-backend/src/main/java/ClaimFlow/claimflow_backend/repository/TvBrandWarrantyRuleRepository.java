package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.TvBrandWarrantyRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TvBrandWarrantyRuleRepository extends JpaRepository<TvBrandWarrantyRule, Long> {
    List<TvBrandWarrantyRule> findByCompanyIdAndIsActiveTrue(UUID companyId);
}
