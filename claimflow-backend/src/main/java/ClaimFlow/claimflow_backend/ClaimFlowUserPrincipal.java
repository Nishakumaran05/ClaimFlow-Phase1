
package ClaimFlow.claimflow_backend;

public record ClaimFlowUserPrincipal(
        long userId,
        String companyId,
        String email
) {}
