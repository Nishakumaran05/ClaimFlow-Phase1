package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    List<Branch> findByCompanyId(UUID companyId);
    Optional<Branch> findByIdAndCompanyId(Long id, UUID companyId);
    Optional<Branch> findByCodeAndCompanyId(String code, UUID companyId);
}
