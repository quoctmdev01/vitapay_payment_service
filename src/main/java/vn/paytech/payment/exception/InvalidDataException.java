package vn.paytech.payment.exception;

import vn.paytech.payment.common.JCode.CommonCode;

public class InvalidDataException extends RestException {


    public InvalidDataException(String message) {
        super(CommonCode.CONFLICT, message);
    }
}
