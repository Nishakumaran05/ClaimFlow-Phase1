
package ClaimFlow.claimflow_backend.controller;

import java.util.List;

import ClaimFlow.claimflow_backend.DTO.loginRequest;
import ClaimFlow.claimflow_backend.DTO.loginResponse;
import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            SecurityContextRepository securityContextRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<loginResponse> login(
            @RequestBody loginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new loginResponse(false,
                            "Username and password are required."));
        }

        List<StoredUser> users = jdbcTemplate.query(
                "SELECT id, company_id, email, password_hash, is_active " +
                        "FROM users WHERE LOWER(username) = LOWER(?) " +
                        "OR LOWER(email) = LOWER(?) LIMIT 1",
                (rs, rowNumber) -> new StoredUser(
                        rs.getLong("id"),
                        rs.getString("company_id"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getBoolean("is_active")),
                request.getUsername().trim(),
                request.getUsername().trim());

        if (users.isEmpty()) {
            return invalidCredentials();
        }

        StoredUser user = users.get(0);

        boolean passwordMatches;
        try {
            passwordMatches = passwordEncoder.matches(
                    request.getPassword(), user.passwordHash());
        } catch (IllegalArgumentException exception) {
            passwordMatches = false;
        }

        if (!user.active() || !passwordMatches) {
            return invalidCredentials();
        }

        var principal = new ClaimFlowUserPrincipal(
                user.id(), user.companyId(), user.email());

        var authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(
                context, httpRequest, httpResponse);

        return ResponseEntity.ok(
                new loginResponse(true, "Login successful."));
    }

    private ResponseEntity<loginResponse> invalidCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new loginResponse(
                        false, "Invalid username or password."));
    }

    private record StoredUser(
            long id,
            String companyId,
            String email,
            String passwordHash,
            boolean active) {}
}
