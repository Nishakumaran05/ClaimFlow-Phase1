package ClaimFlow.claimflow_backend;

import ClaimFlow.claimflow_backend.security.ClaimFlowUserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CompanyClaimIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void companyBUserCannotAccessCompanyAClaim() throws Exception {

        Long companyAClaimId = jdbcTemplate.queryForObject(
                "SELECT id FROM claim WHERE claim_number = ?",
                Long.class,
                "W3-A-CLAIM-001"
        );

        mockMvc.perform(
                get("/api/claims/{claimId}", companyAClaimId)
                        .with(httpBasic("companyb_user", "Week3Test@2026"))
        )
        .andExpect(status().isNotFound());
    }
}