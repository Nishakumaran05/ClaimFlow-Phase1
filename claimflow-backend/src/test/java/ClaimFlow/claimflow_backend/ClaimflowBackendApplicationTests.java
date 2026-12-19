package ClaimFlow.claimflow_backend;

import ClaimFlow.claimflow_backend.domain.*;
import ClaimFlow.claimflow_backend.repository.*;
import ClaimFlow.claimflow_backend.service.PlanCsvLoaderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class ClaimflowBackendApplicationTests {

    private static final UUID SAS_COMPANY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("claimflow_db_test")
            .withUsername("claimflow_test")
            .withPassword("claimflow_test_pw");

    @DynamicPropertySource
    static void registerDataSourceProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private ClaimStageHistoryRepository stageHistoryRepository;

    @Autowired
    private PlanCsvLoaderService planCsvLoaderService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void flywayHistoryShowsAllMigrationsAsSuccessAndAllBusinessTablesHaveCompanyId() {
        List<Map<String, Object>> history = jdbcTemplate.queryForList(
                "SELECT version, script, success FROM flyway_schema_history ORDER BY installed_rank ASC");

        assertThat(history).hasSizeGreaterThanOrEqualTo(9);
        assertThat(history).allSatisfy(row
                -> assertThat(((Number) row.get("success")).intValue()).isEqualTo(1));

        List<String> businessTables = jdbcTemplate.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = DATABASE()
                  AND table_type = 'BASE TABLE'
                  AND table_name <> 'flyway_schema_history'
                ORDER BY table_name
                """,
                String.class);

        assertThat(businessTables).contains(
                "organisation",
                "branch",
                "role",
                "users",
                "user_branch",
                "plan",
                "claim",
                "claim_stage_history"
        );

        for (String table : businessTables) {
            List<Map<String, Object>> cols = jdbcTemplate.queryForList(
                    """
                    SELECT column_name, is_nullable
                    FROM information_schema.columns
                    WHERE table_schema = DATABASE()
                      AND table_name = ?
                      AND column_name = 'company_id'
                    """,
                    table);

            assertThat(cols)
                    .as("Table %s must have non-null company_id column", table)
                    .hasSize(1);
            assertThat(cols.get(0).get("IS_NULLABLE") != null
                    ? cols.get(0).get("IS_NULLABLE")
                    : cols.get(0).get("is_nullable"))
                    .isEqualTo("NO");
        }
    }

    @Test
    void seedDataExistsForSuvidhaAssure() throws Exception {
        assertThat(organisationRepository.findByCompanyId(SAS_COMPANY_ID)).isPresent();
        assertThat(branchRepository.findByCompanyId(SAS_COMPANY_ID)).hasSize(3);
        assertThat(roleRepository.findByCompanyId(SAS_COMPANY_ID)).hasSize(6);
        assertThat(userRepository.findByUsernameAndCompanyId("naveen.dsouza", SAS_COMPANY_ID)).isPresent();

        mockMvc.perform(get("/api/auth/me")
                .with(httpBasic("naveen.dsouza", "Naveen@2026")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("naveen.dsouza"));
    }

    @Test
    void csvPlanLoaderNormalizesAndIsIdempotent() {
        String syntheticCsv = String.join("\n",
                "PLAN_NO,CUSTOMER,MOBILE,PINCODE,CATEGORY,BRAND_MODEL,SERIAL_NO,INVOICE_DT,INVOICE_VAL,PLAN_TYPE,PLAN_START,PLAN_END,RETAILER",
                "TEST-0001,Test Customer A,9999900001,201301,REF,Demo Fridge 260L,SER-0001,10-05-2024,\"26,829\",EW2,10-05-2024,09/05/26,Demo Store",
                "TEST-0002,Test Customer B,9999900002,110024,Mobile Phone,Demo Phone X,SER-0002,31-Oct-2025,Rs.18499,ADLD,31-10-2025,30-10-2026,Demo Store",
                "TEST-0001,Test Customer A,9999900001,201301,Refrigerator,Demo Fridge 260L,SER-0001,10-05-2024,26829,EW2,10-05-2025,09-05-2027,Demo Store"
        );

        byte[] csvBytes = syntheticCsv.getBytes(StandardCharsets.UTF_8);

        // Record the initial number of matching plans.
        Integer plansBefore = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan WHERE plan_no IN (?, ?)",
                Integer.class,
                "TEST-0001", "TEST-0002"
        );

        // First load
        PlanImportBatch batch1 = planCsvLoaderService.importCsv(
                SAS_COMPANY_ID, "synthetic.csv", csvBytes, null
        );

        assertThat(batch1.getTotalRows()).isEqualTo(3);
        assertThat(batch1.getSkippedCount()).isEqualTo(1);

        assertThat(batch1.getTotalRows()).isEqualTo(
                batch1.getLoadedAsIsCount()
                + batch1.getLoadedWithCorrectionCount()
                + batch1.getSkippedCount()
        );

        Plan loadedEw2 = planRepository.findByPlanNoAndCompanyId(
                "TEST-0001", SAS_COMPANY_ID
        ).orElseThrow();

        assertThat(loadedEw2.getCategory()).isEqualTo("REFRIGERATOR");
        assertThat(loadedEw2.getInvoiceValuePaise()).isEqualTo(2682900L);
        assertThat(loadedEw2.getCoverageStartDate())
                .isEqualTo(LocalDate.of(2025, 5, 10));

        // Verify the first load created exactly two plans.
        Integer plansAfterFirstLoad = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan WHERE plan_no IN (?, ?)",
                Integer.class,
                "TEST-0001", "TEST-0002"
        );

        assertThat(plansAfterFirstLoad).isEqualTo(plansBefore + 2);

        // Verify three source rows have three report entries.
        Integer reportsAfterFirstLoad = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_import_row_report WHERE batch_id = ?",
                Integer.class,
                batch1.getId()
        );

        assertThat(reportsAfterFirstLoad).isEqualTo(3);

        // Second load using the same CSV.
        PlanImportBatch batch2 = planCsvLoaderService.importCsv(
                SAS_COMPANY_ID, "synthetic.csv", csvBytes, null
        );

        // The second load should return the original batch.
        assertThat(batch2.getId()).isEqualTo(batch1.getId());

        // Verify that no additional plans were created.
        Integer plansAfterSecondLoad = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan WHERE plan_no IN (?, ?)",
                Integer.class,
                "TEST-0001", "TEST-0002"
        );

        assertThat(plansAfterSecondLoad).isEqualTo(plansAfterFirstLoad);

        // Verify that no additional row reports were created.
        Integer reportsAfterSecondLoad = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_import_row_report WHERE batch_id = ?",
                Integer.class,
                batch1.getId()
        );

        assertThat(reportsAfterSecondLoad).isEqualTo(reportsAfterFirstLoad);
    }

    @Test
    @WithMockUser(username = "auditor")
    void crossCompanyAccessReturnsNotFound() throws Exception {
        Organisation otherOrg = new Organisation();
        UUID otherCompanyId = UUID.randomUUID();
        otherOrg.setCompanyId(otherCompanyId);
        otherOrg.setCode("OTHER_" + otherCompanyId.toString().substring(0, 6));
        otherOrg.setName("Other Corp");
        otherOrg.setLegalName("Other Corp Pvt Ltd");
        organisationRepository.save(otherOrg);

        Branch branch = branchRepository.findByCodeAndCompanyId("NOIDA_HQ", SAS_COMPANY_ID).orElseThrow();
        Role agentRole = roleRepository.findByCodeAndCompanyId("CONTACT_CENTRE_AGENT", SAS_COMPANY_ID).orElseThrow();

        User agent = new User();
        agent.setCompanyId(SAS_COMPANY_ID);
        agent.setRole(agentRole);
        agent.setUsername("agent_test_" + System.nanoTime());
        agent.setFullName("Test Agent");
        agent.setEmail("agent_" + System.nanoTime() + "@example.com");
        agent.setPasswordHash("hashed");
        agent = userRepository.save(agent);

        Plan plan = new Plan();
        plan.setCompanyId(SAS_COMPANY_ID);
        plan.setPlanNo("ISO-" + System.nanoTime());
        plan.setCustomerName("Synthetic Customer");
        plan.setMobile("9000011111");
        plan.setCategory("AC");
        plan.setPlanType("ADLD");
        plan.setCoverageStartDate(LocalDate.of(2026, 1, 1));
        plan.setCoverageEndDate(LocalDate.of(2026, 12, 31));
        plan = planRepository.save(plan);

        Claim claim = new Claim();
        claim.setCompanyId(SAS_COMPANY_ID);
        claim.setClaimNumber("NOIDA/2026-27/00001-" + System.nanoTime());
        claim.setBranch(branch);
        claim.setPlan(plan);
        claim.setFaultType("ACCIDENTAL_DAMAGE");
        claim.setFaultDescription("Screen crack");
        claim.setDateOfFault(LocalDate.of(2026, 6, 1));
        claim.setCurrentStage("REGISTERED");
        claim.setCreatedByUser(agent);
        claim.setUpdatedByUser(agent);
        claim = claimRepository.save(claim);

        ClaimStageHistory history = new ClaimStageHistory();
        history.setCompanyId(SAS_COMPANY_ID);
        history.setClaim(claim);
        history.setFromStage(null);
        history.setToStage("REGISTERED");
        history.setActionType("TRANSITION");
        history.setChangedByUser(agent);
        history.setBranch(branch);
        stageHistoryRepository.save(history);

        mockMvc.perform(get("/api/claims/" + claim.getId())
                .header("X-Company-Id", SAS_COMPANY_ID.toString()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/claims/" + claim.getId())
                .header("X-Company-Id", otherCompanyId.toString()))
                .andExpect(status().isNotFound());
    }
}
