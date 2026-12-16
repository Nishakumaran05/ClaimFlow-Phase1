package ClaimFlow.claimflow_backend.repository;

import ClaimFlow.claimflow_backend.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByIdAndCompanyId(Long id, UUID companyId);
    Optional<User> findByUsernameAndCompanyId(String username, UUID companyId);
}
