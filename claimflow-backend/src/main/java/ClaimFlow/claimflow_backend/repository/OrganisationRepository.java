package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.Organisation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrganisationRepository extends JpaRepository<Organisation, Long> {
    Optional<Organisation> findByCode(String code);
    Optional<Organisation> findByCompanyId(UUID companyId);
}
