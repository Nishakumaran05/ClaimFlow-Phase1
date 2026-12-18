package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, Long> {
    List<Role> findByCompanyId(UUID companyId);
    Optional<Role> findByCodeAndCompanyId(String code, UUID companyId);
}
