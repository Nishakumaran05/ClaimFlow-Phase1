package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.ClaimStageHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimStageHistoryRepository extends JpaRepository<ClaimStageHistory, Long> {
    List<ClaimStageHistory> findByClaimIdAndCompanyIdOrderByChangedAtAsc(Long claimId, UUID companyId);
}
