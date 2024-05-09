package vn.paytech.payment.service.facade.payment.zalopay.execute.io;

public interface ZaloPayIpnResponses {

	static ZaloPayIpnResponse ok() {
		return ok(null);
	}

	static ZaloPayIpnResponse ok(String message) {
		return response("1", message);
	}

	static ZaloPayIpnResponse failure() {
		return ok(null);
	}

	static ZaloPayIpnResponse failure(String message) {
		return response("-1", message);
	}

	static ZaloPayIpnResponse response(String status, String message) {
		return ZaloPayIpnResponse.builder().returnCode(status).returnMessage(message).build();
	}

}
