package ClaimFlow.claimflow_backend.security;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ClaimFlowUserDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbcTemplate;

    public ClaimFlowUserDetailsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        String sql = """
                SELECT id, company_id, username, password_hash, active
                FROM app_user
                WHERE username = ?
                """;

        List<ClaimFlowUserPrincipal> users = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ClaimFlowUserPrincipal(
                        rs.getLong("id"),
                        rs.getLong("company_id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getBoolean("active")
                ),
                username
        );

        if (users.isEmpty()) {
            throw new UsernameNotFoundException(
                    "User not found: " + username
            );
        }

        return users.get(0);
    }
}
