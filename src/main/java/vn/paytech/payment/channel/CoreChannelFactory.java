package vn.paytech.payment.channel;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.MerchantIpnBodyRequestConfig;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.security.ChannelAuthenticator;
import vn.paytech.payment.security.impl.CommonChannelAuthenticator;
import vn.paytech.payment.service.InMemoryNapasRoutingService;
import vn.paytech.payment.service.MerchantIpnBodyRequestService;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.promotion.EpointPromotion;
import vn.paytech.payment.service.promotion.NotAllowedPromotion;
import vn.paytech.payment.utils.Utils;

@Component
@RequiredArgsConstructor
public class CoreChannelFactory {

	private static final Logger logger = LoggerFactory.getLogger(CoreChannelFactory.class);

	private final ApplicationContext applicationContext;
	private final MerchantService merchantService;
	private final MerchantIpnBodyRequestService merchantIpnBodyRequestService;
	private final InMemoryNapasRoutingService napasRoutingService;

	@Value("${merchant.ipn.body.fields:}")
	private String[] defaultIpnBodyRequestFields;

	private Map<String, MerchantConfig> merchantConfigMap;

	@PostConstruct
	public void init() throws Exception {
		refreshMerchantConfigs();
	}

	// ------------ CREATION ------------

	public CoreChannel createCoreChannel(Order order) {
		DefaultCoreChannel coreChannel = createCoreChannel(order.getChannel());
		coreChannel.setOrder(order);
		if (coreChannel.getConfig().isEnableVoucher()) {
			coreChannel.initCorePromotion(applicationContext.getBean(EpointPromotion.class));
		} else {
			coreChannel.setCorePromotion(applicationContext.getBean(NotAllowedPromotion.class));
		}
		return coreChannel;
	}

	public DefaultCoreChannel createCoreChannel(String channel) {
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
		coreChannel.setIpnBodyRequestFields(merchantConfig.getIpnBodyRequestFields());
		return coreChannel;
	}

	// ------------ REFRESH ------------

	public void refreshMerchantConfig(long id) {
		logger.info("[CORE CHANNEL REFRESH] Merchant[{}]", id);
		// @formatter:off
		MerchantConfig merchantConfig = merchantService.findMerchant(id, null, Status.ACTIVE)
			.map(merchant -> 
				new MerchantConfig(
					merchant.getChannel(), 
					merchant, 
					getIpnBodyRequestFields(merchant), 
					new CommonChannelAuthenticator(merchant)
				)
			)
			.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy thông tin merchant."));
		merchantConfigMap.put(merchantConfig.getChannel(), merchantConfig);
		// @formatter:on
	}

	public void refreshMerchantConfigs() {
		logger.info("[CORE CHANNEL REFRESH] ALL");
		napasRoutingService.init();
		// @formatter:off
		merchantConfigMap = merchantService.findMerchants("ACTIVE").stream()
			.map(merchant -> 
				new MerchantConfig(
					merchant.getChannel(), 
					merchant, 
					getIpnBodyRequestFields(merchant), 
					new CommonChannelAuthenticator(merchant)
				)
			)
			.collect(Collectors.toMap(MerchantConfig::getChannel, Function.identity()));
		// @formatter:on
	}

	// ------------ UTIL ------------

	protected String[] getIpnBodyRequestFields(Merchant merchant) {
		// @formatter:off
		List<MerchantIpnBodyRequestConfig> ls = merchantIpnBodyRequestService.findMerchantIpnBodyRequestConfig(merchant, "ACTIVE");
		return ls.isEmpty() 
				? defaultIpnBodyRequestFields
				: ls.stream().map(MerchantIpnBodyRequestConfig::getKey).collect(Collectors.toList()).toArray(new String[0]);
		// @formatter:on
	}

}

@Data
@RequiredArgsConstructor
class MerchantConfig {
	private final String channel;
	private final Merchant merchant;
	private final String[] ipnBodyRequestFields;
	private final ChannelAuthenticator authenticator;
}