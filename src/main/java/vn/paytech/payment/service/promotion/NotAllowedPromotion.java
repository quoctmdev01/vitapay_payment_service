package vn.paytech.payment.service.promotion;

import java.io.IOException;
import java.security.GeneralSecurityException;

import org.springframework.context.annotation.Scope;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.exception.RestException;

@Getter
@Setter
@Component
@Scope("prototype")
public class NotAllowedPromotion extends CorePromotion {
	
	@Override
	public long calculatePromotionAmount() {
		return 0;
	}

	@Override
	public void check() throws JsonProcessingException, IOException, GeneralSecurityException {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	@Override
	public void lock() {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	@Override
	public void approve() throws JsonProcessingException, IOException, GeneralSecurityException {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	@Override
	public void unlock() throws JsonProcessingException, IOException, GeneralSecurityException {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	@Override
	protected void revert() throws JsonProcessingException, IOException, GeneralSecurityException {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	@Override
	public void checkAndLock() throws JsonProcessingException, IOException, GeneralSecurityException {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	@Override
	public ClientHttpRequestFactory clientHttpRequestFactory() {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

}
