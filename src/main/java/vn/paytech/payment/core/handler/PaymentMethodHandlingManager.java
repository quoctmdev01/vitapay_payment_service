package vn.paytech.payment.core.handler;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.core.payment_method.PaymentMethod;
import vn.paytech.payment.core.payment_option.PaymentOption;
import vn.paytech.payment.entity.PaymentMethodConfig;
import vn.paytech.payment.entity.PaymentMethodConfigGroup;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.PaymentMethodConfigGroupService;
import vn.paytech.payment.service.PaymentMethodConfigService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.utils.AssertUtil;

@Component
@RequiredArgsConstructor
public class PaymentMethodHandlingManager {

	private static final Logger logger = LoggerFactory.getLogger(PaymentMethodHandlingManager.class);

	protected final PaymentService paymentService;
	protected final PaymentMethodConfigService paymentMethodConfigService;
	protected final PaymentMethodConfigGroupService paymentMethodConfigGroupService;
	protected final ApplicationContext applicationContext;

	protected Map<String, PaymentMethodHandler<?, ?>> paymentMethodHandlers;
	protected Map<Method, PaymentProvider> defaultPaymentProviders;

	@PostConstruct
	void init() {
		// @formatter:off
		paymentMethodHandlers = applicationContext.getBeansOfType(PaymentMethodHandler.class).values().stream()
				.filter(p -> p.getClass().isAnnotationPresent(PaymentHandler.class))
				.collect(Collectors.toMap(p -> getPaymentHandlerId(p.getClass().getAnnotation(PaymentHandler.class).method(), p.getClass().getAnnotation(PaymentHandler.class).provider()), Function.identity()));
		defaultPaymentProviders = paymentMethodConfigService.findPaymentMethodConfigs(1).stream().collect(Collectors.toMap(PaymentMethodConfig::getPaymentMethod, PaymentMethodConfig::getPaymentProvider));
		// @formatter:on
	}

	public PaymentMethodHandler<?, ?> getPaymentMethodHandler(Method method, PaymentProvider provider) {
		// @formatter:off
		return Optional.of(getPaymentHandlerId(method, provider))
				.map(paymentMethodHandlers::get)
				.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE, "Phương thức thanh toán đang được bảo trì hoặc không hỗ trợ, vui lòng thử lại sau."));
		// @formatter:on
	}

	public PaymentProvider getPaymentProvider(CalculateFeeData calculatePaymentFee, PaymentMethod paymentMethod,
			PaymentOption paymentOption, CoreChannel merchantChannel) {
		// @formatter:off
		PaymentMethodConfigGroup paymentMethodConfigGroup = paymentMethodConfigGroupService.findPaymentMethodConfigGroup(merchantChannel.getConfig().getId(), paymentMethod.getMethod())
			.orElseThrow(() -> {
				logger.warn("PaymentMethod not configurated. Channel[{}] Amount[{}] Method[{}]", merchantChannel.getConfig().getChannel(), calculatePaymentFee.getAmount(), paymentMethod);
				return new RestException(CommonCode.FEATURE_NOT_AVAILABLE, "Phương thức thanh toán đang được bảo trì hoặc không hỗ trợ, vui lòng thử lại sau.");
			});
		AssertUtil.isTrue(paymentMethodConfigGroup.getActive() == 1, new RestException(CommonCode.FEATURE_NOT_AVAILABLE, "Phương thức thanh toán đang được bảo trì hoặc không hỗ trợ, vui lòng thử lại sau."));
		PaymentProvider provider = Optional.ofNullable(paymentMethodConfigGroup.getPaymentProvider()).orElseGet(() -> defaultPaymentProviders.get(paymentMethod.getMethod()));
		return provider;
		// @formatter:on
	}

	protected String getPaymentHandlerId(Method method, PaymentProvider provider) {
		return String.format("%s|%s", method.name(), provider.name());
	}
}
