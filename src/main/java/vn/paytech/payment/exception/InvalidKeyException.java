package vn.paytech.payment.exception;

public class InvalidKeyException extends RestException {


    public InvalidKeyException(String message) {
        super(message);
    }
    public InvalidKeyException(String tenantKey, String status,String message) {
        super(message);
    }
}
