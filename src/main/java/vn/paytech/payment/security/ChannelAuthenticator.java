package vn.paytech.payment.security;

public interface ChannelAuthenticator {

	boolean isVerify(String data, String signature);

	String generateSignature(String data) throws Exception;

	String encrypt(String data) throws Exception;

	String decrypt(String encryptedData) throws Exception;

	String generateChecksum(String data) throws Exception;

	/**
	 * Verify chữ ký channel gửi sang với public key của merchant
	 */
	boolean isVerifyRequest(String data, String signature);

}
