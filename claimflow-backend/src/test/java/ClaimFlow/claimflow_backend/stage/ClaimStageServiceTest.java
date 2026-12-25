package ClaimFlow.claimflow_backend.stage;

import java.util.List;
import java.util.Map;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import static ClaimFlow.claimflow_backend.stage.ClaimStage.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ClaimStageServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ClaimStageService service = new ClaimStageService(jdbc);
    private final ClaimFlowUserPrincipal actor = new ClaimFlowUserPrincipal(7, "company", "test");

    private void current(ClaimStage stage, int canReopen) {
        when(jdbc.queryForList(anyString(), (Object) any(), any(), any())).thenReturn(List.of(
                Map.of("current_stage", stage.name(), "branch_id", 4L, "can_reopen", canReopen)));
    }

    @Test
    void allowedMoveUpdatesClaimAndWritesActorToHistory() {
        current(REGISTERED, 0);
        var result = service.move(12, actor, new ClaimStageService.MoveRequest(PARTNER_ASSIGNED, null, false));
        assertEquals(PARTNER_ASSIGNED, result.stage());
        verify(jdbc).update(contains("UPDATE claim SET"), eq("PARTNER_ASSIGNED"), eq(7L),
                eq("PARTNER_ASSIGNED"), eq("PARTNER_ASSIGNED"), eq(0), eq(0), isNull(),
                eq("PARTNER_ASSIGNED"), isNull(), eq("company"), eq(12L));
        verify(jdbc).update(contains("INSERT INTO claim_stage_history"), eq("company"), eq(12L),
                eq("REGISTERED"), eq("PARTNER_ASSIGNED"), eq("TRANSITION"), eq(7L), eq(4L), isNull());
    }

    @Test
    void disallowedMoveDoesNotWrite() {
        current(REGISTERED, 0);
        var error = assertThrows(ResponseStatusException.class, () ->
                service.move(12, actor, new ClaimStageService.MoveRequest(CLOSED, null, false)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void missingOrUnauthorizedClaimDoesNotWrite() {
        when(jdbc.queryForList(anyString(), (Object) any(), any(), any())).thenReturn(List.of());
        var error = assertThrows(ResponseStatusException.class, () ->
                service.move(12, actor, new ClaimStageService.MoveRequest(PARTNER_ASSIGNED, null, false)));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void reopeningRequiresTimeWindowSameFaultAndReason() {
        current(CLOSED, 0);
        assertThrows(ResponseStatusException.class, () ->
                service.move(12, actor, new ClaimStageService.MoveRequest(REGISTERED, "same fault", true)));
        current(CLOSED, 1);
        assertThrows(ResponseStatusException.class, () ->
                service.move(12, actor, new ClaimStageService.MoveRequest(REGISTERED, "", true)));
        assertThrows(ResponseStatusException.class, () ->
                service.move(12, actor, new ClaimStageService.MoveRequest(REGISTERED, "different", false)));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
        assertEquals(REGISTERED, service.move(12, actor,
                new ClaimStageService.MoveRequest(REGISTERED, "Same fault returned", true)).stage());
    }
}
