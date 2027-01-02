package ClaimFlow.claimflow_backend.claims;

import java.util.Map;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;

@Configuration
@EnableConfigurationProperties(ClaimWorkflowConfiguration.Rules.class)
public class ClaimWorkflowConfiguration {
    @ConfigurationProperties(prefix = "claim.documents")
    public record Rules(Map<ClaimType, Set<DocumentKind>> required) {}

    @Bean
    ClaimStageWorkflow claimStageWorkflow(Rules rules) {
        var checklist = new ClaimDocumentChecklist(rules.required() == null ? Map.of() : rules.required());
        return new ClaimStageWorkflow(new ApprovedClaimDocumentGate(checklist));
    }
}
