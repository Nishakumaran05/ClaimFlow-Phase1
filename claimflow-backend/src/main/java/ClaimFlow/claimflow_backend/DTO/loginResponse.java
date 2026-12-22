package ClaimFlow.claimflow_backend.DTO;

public class loginResponse {
    private final boolean success;
    private final String message;

    public loginResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
