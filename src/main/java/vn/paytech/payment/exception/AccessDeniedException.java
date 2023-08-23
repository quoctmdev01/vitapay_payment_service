package vn.paytech.payment.exception;

import vn.paytech.payment.common.JCode.CommonCode;

public class AccessDeniedException extends RestException {

    private String tenantKey;
    private String status;

    public AccessDeniedException(String message) {
        super(CommonCode.ACCESS_DENY,message);
    }
    public AccessDeniedException(String tenantKey, String status,String message) {
        super(CommonCode.ACCESS_DENY, message);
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

