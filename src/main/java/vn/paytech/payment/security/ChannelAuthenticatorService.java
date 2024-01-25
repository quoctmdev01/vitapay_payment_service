package vn.paytech.payment.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.exception.RestException;

@Service
public class ChannelAuthenticatorService {

	private static final Logger logger = LoggerFactory.getLogger(ChannelAuthenticatorService.class);

	@Autowired
	private ApplicationContext context;

	public boolean isVerify(String data, String signature, AuthenticatedChannel channel) {
		try {
			return getAuthenticator(channel).isVerify(data, signature);
		} catch (Exception e) {
			logger.error("Verify thất bại, channel : {}", channel);
		}
		return false;
	}

	public String generateSignature(String data, AuthenticatedChannel channel) throws Exception {
		try {
			return getAuthenticator(channel).generateSignature(data);
		} catch (Exception e) {
			logger.error("Mã hóa thất bại, hãy thử lại sau.");
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
	}

	public String encrypt(String data, AuthenticatedChannel channel) throws Exception {
		try {
			return getAuthenticator(channel).encrypt(data);
		} catch (Exception e) {
			logger.error("Mã hóa thất bại, hãy thử lại sau.");
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
	}

	public String decrypt(String encryptedData, AuthenticatedChannel channel) throws Exception {
		try {
			return getAuthenticator(channel).decrypt(encryptedData);
		} catch (Exception e) {
			logger.error("Mã hóa thất bại, hãy thử lại sau.");
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
	}

	public String generateChecksum(String data, AuthenticatedChannel channel) throws Exception {
		try {
			return getAuthenticator(channel).generateChecksum(data);
		} catch (Exception e) {
			logger.error("Mã hóa thất bại, hãy thử lại sau.");
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
	}

	public boolean isVerifyRequest(String data, String signature, AuthenticatedChannel channel) {
		try {
			return getAuthenticator(channel).isVerifyRequest(data, signature);
		} catch (Exception e) {
			logger.error("Verify request thất bại, channel : {}", channel);
		}
		return false;
	}

	private ChannelAuthenticator getAuthenticator(AuthenticatedChannel channel) {
		try {
			return context.getBean(channel.getAuthenticatorClazz());
		} catch (Exception e) {
			logger.warn("Không thể tìm thấy ChannelAuthenticator với channel : {}", channel.name());
			throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
		}
	}

}
