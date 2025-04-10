package vn.paytech.payment.security;

public interface ChannelAuthenticator {

	/**
	 * <p>
	 * Verify signature từ hàm {@link ChannelAuthenticator.generateSignature}
	 * <p>
	 * Sử dụng key nội bộ
	 */
	boolean isVerify(String data, String signature);

	/**
	 * <p>
	 * Generate signature cho hàm {@link ChannelAuthenticator.isVerify}
	 * <p>
	 * Sử dụng key nội bộ
	 */
	String generateSignature(String data);

	/**
	 * <p>
	 * Encrypt data cho hàm {@link ChannelAuthenticator.decrypt}
	 * <p>
	 * Sử dụng key nội bộ
	 */
	String encrypt(String data);

	/**
	 * <p>
	 * Decrypt data từ hàm {@link ChannelAuthenticator.encrypt}
	 * <p>
	 * Sử dụng key nội bộ
	 */
	String decrypt(String encryptedData);

	/**
	 * <p>
	 * Tạo checksum
	 * <p>
	 * Sử dụng key đối xứng
	 */
	String generateChecksum(String data);

	/**
	 * <p>
	 * Verify merchant request signature
	 * <p>
	 * Sử dụng public key của merchant
	 */
	boolean isVerifyRequest(String data, String signature);

	/**
	 * <p>
	 * Generate signature response cho merchant
	 * <p>
	 * Sử dụng private key với merchant
	 */
	String generateResponseSignature(String data);

}
