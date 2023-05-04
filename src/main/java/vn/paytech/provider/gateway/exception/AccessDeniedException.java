package vn.paytech.provider.gateway.exception;


public class AccessDeniedException extends RestException {

    private String tenantKey;
    private String status;

    public AccessDeniedException(String message) {
        super(message);
    }
    public AccessDeniedException(String tenantKey, String status,String message) {
        super(message);
        this.tenantKey=tenantKey;
        this.status=status;
    }

    public String getTenantKey() {
        return tenantKey;
    }

    public String getStatus() {
        return status;
    }
}

