package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.Claim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    Optional<Claim> findByIdAndCompanyId(Long id, UUID companyId);
    Optional<Claim> findByClaimNumberAndCompanyId(String claimNumber, UUID companyId);
    List<Claim> findByPlanIdAndCompanyId(Long planId, UUID companyId);
    List<Claim> findByServicePartnerIdAndCompanyId(Long servicePartnerId, UUID companyId);
}
