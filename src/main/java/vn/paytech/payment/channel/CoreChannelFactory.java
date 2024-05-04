package vn.paytech.payment.channel;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.security.ChannelAuthenticator;
import vn.paytech.payment.security.impl.CommonChannelAuthenticator;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.promotion.EpointPromotion;
import vn.paytech.payment.service.promotion.NotAllowedPromotion;
import vn.paytech.payment.utils.Utils;

@Component
@RequiredArgsConstructor
public class CoreChannelFactory {

	private final ApplicationContext applicationContext;
	private final MerchantService merchantService;

	private Map<String, MerchantConfig> merchantConfigMap;

	@PostConstruct
	public void init() throws Exception {
		// @formatter:off
		merchantConfigMap = merchantService.findMerchants("ACTIVE").stream()
				.map(merchant -> new MerchantConfig(merchant.getChannel(), merchant, new CommonChannelAuthenticator(merchant)))
				.collect(Collectors.toMap(MerchantConfig::getChannel, Function.identity()));
		// @formatter:on
	}

	public CoreChannel createCoreChannel(String channel) {
		DefaultCoreChannel coreChannel = null;
		MerchantConfig merchantConfig = null;

		merchantConfig = Optional.ofNullable(merchantConfigMap.get(channel))
				.orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID, "Channel không hợp lệ."));

		switch (merchantConfig.getMerchant().getInitType()) {
		case CUSTOM:
			coreChannel = applicationContext.getBean(Utils.getBeanChannel(channel), DefaultCoreChannel.class);
			break;
		default:
			coreChannel = applicationContext.getBean(DefaultCoreChannel.class);
		}
		coreChannel.setConfig(merchantConfig.getMerchant());
		coreChannel.setAuthenticator(merchantConfig.getAuthenticator());
		
		if (coreChannel.getConfig().isEnableVoucher()) {
			coreChannel.setCorePromotion(applicationContext.getBean(EpointPromotion.class));
		} else {
			coreChannel.setCorePromotion(applicationContext.getBean(NotAllowedPromotion.class));
		}
		
		return coreChannel;
	}

}

@Data
@RequiredArgsConstructor
class MerchantConfig {
	private final String channel;
	private final Merchant merchant;
	private final ChannelAuthenticator authenticator;
}