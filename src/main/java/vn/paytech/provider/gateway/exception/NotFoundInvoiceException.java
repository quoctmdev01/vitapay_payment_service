package vn.paytech.provider.gateway.exception;

public class NotFoundInvoiceException extends RuntimeException{

	private static final long serialVersionUID = 1L;

	public NotFoundInvoiceException(String message) {
		super(message);
	}
}

