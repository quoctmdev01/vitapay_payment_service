package vn.paytech.payment.core.handler.card.international.fptpay;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Optional;

import javax.annotation.PostConstruct;
import javax.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.core.common.MixInMapper;
import vn.paytech.payment.core.handler.DefaultPaymentMethodHandler;
import vn.paytech.payment.core.handler.PaymentHandler;
import vn.paytech.payment.core.handler.PaymentProvider;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.FptPayConnect;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayPayment;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayTxn;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request.FtpPayRequestParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.response.FptPayResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn.FptPayIpnRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.redirect.FptPayCallbackRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve.FptPayRetrieveResponse;
import vn.paytech.payment.core.operation.PaymentOperation;
import vn.paytech.payment.core.operation.PaymentOperationResult;
import vn.paytech.payment.core.operation.action.ActionType;
import vn.paytech.payment.core.operation.action.NextAction;
import vn.paytech.payment.core.operation.data.PaymentOperationData;
import vn.paytech.payment.core.payment_method.Card;
import vn.paytech.payment.core.payment_method.PaymentMethod;
import vn.paytech.payment.core.payment_option.PaymentOption;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.napas.NapasAuthenticationScheme;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.commander.PaymentCommander;
import vn.paytech.payment.utils.AssertUtil;

@Component
@RequiredArgsConstructor
@PaymentHandler(provider = PaymentProvider.FPT_PAY, method = Method.INTERNATIONAL_CARD)
public class FptPayInternationalCardPaymentMethodHandler
		extends DefaultPaymentMethodHandler<FptPayIpnRequest, FptPayCallbackRequest> {

	private static final Logger logger = LoggerFactory.getLogger(FptPayInternationalCardPaymentMethodHandler.class);

	protected final FptPayConnect fptPayConnect;
	protected final Validator validator;

	protected final PaymentService paymentService;
	protected final OrderService orderService;
	protected final CardTokenService cardTokenService;
	protected final CoreChannelFactory coreChannelFactory;
	protected final MixInMapper mixInMapper;

	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;

	@Value("${fptpay.config.payment_method_option:0}")
	protected Integer PAYMENT_METHOD_OPTION;

	protected DateFormat formatter;

	@PostConstruct
	protected void init() {
		formatter = new SimpleDateFormat("YYYY/MM/DD HH:mm:ss");
	}

	// @formatter:off
	@Override
	public PaymentOperation<PaymentOperationData> attempt(String id, long amount, Order order, PaymentMethod paymentMethod, PaymentOption paymentOption, CoreChannel merchantChannel) {
		logger.info("[PaymentMethodHandler] Attempt Request : Channel[{}] Payment[{}] Amount[{}] PaymentMethod[{}] PaymentOption[{}]", merchantChannel.getConfig().getChannel(), id, amount, mixInMapper.apply(paymentMethod), mixInMapper.apply(paymentOption));
		final Payment payment = createPayment(id, amount, order, paymentMethod);
		payment.setBankCode(BankIssue.FPT_PAY.name());
		payment.setParentId(id);
		
		commandExecutorService.transactional().execute(
			paymentCommander.doPersist(payment)
		);
		
		final CardToken cardToken = StringUtils.hasText(paymentMethod.getToken()) ? retrieveToken(paymentMethod.getToken(), order.getPayerId(), merchantChannel) : initToken(id, order.getPayerId(), paymentMethod, merchantChannel);
		payment.setAuthorizationId(cardToken.getId());
		
		FtpPayRequestParam param = FtpPayRequestParam.builder()
			.id(payment.getId())
			.amount(payment.getAmount())
			.paymentMethodOption(PAYMENT_METHOD_OPTION)
			.build();
		
		if(StringUtils.hasText(paymentMethod.getToken())) {
			payment.setCardNumber(cardToken.getCardNumber());
			param.setToken(Optional.ofNullable(cardToken.getToken()).filter(StringUtils::hasText).map(merchantChannel.getAuthenticator()::decrypt).orElse(null));
		} else {
			payment.setAuthorizationId(cardToken.getId());
			payment.setCardNumber(cardToken.getCardNumber());
			param.setCard(paymentMethod.getCard());
			param.setReturnToken(paymentOption.isTokenization() && merchantChannel.getConfig().isInternationalCardToken());
		}
		
		commandExecutorService.transactional().execute(
			paymentCommander.doPersist(payment),
			paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.AUTHORIZING)
		);
		
		FptPayResponse response = fptPayConnect.init(param);

		switch (Optional.ofNullable(response.getResult()).map(FptPayResult::getCode).orElse("")) {
		case "":
			break;
		case "200":
			AssertUtil.isTrue(Optional.ofNullable(response.getOrder()).map(FptPayOrder::getStatus).orElse("").equals("SUCCESS"), "[FPT PAY] Trạng thái giao dịch không hợp lệ.");
			AssertUtil.isTrue(Optional.ofNullable(response.getTxn()).map(FptPayTxn::getAmount).map(Long::valueOf).map(Long::longValue).orElse(-1l) == payment.getAmount().longValue(), "[FPT PAY] Số tiền không khớp, vui lòng kiểm tra lại.");
			payment.setCardBrand(Optional.ofNullable(response.getPayment()).map(FptPayPayment::getCardBrand).orElse(null));
			payment.setRefId(Optional.ofNullable(response.getTxn()).map(FptPayTxn::getCode).orElse(null));
			
			commandExecutorService.transactional().execute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				paymentCommander.doPersist(payment)
			);
			
			CardToken encryptedCardToken = Optional.ofNullable(response)
				.map(FptPayResponse::getToken)
				.flatMap(ipnToken -> Try.of(() -> encryptToken(response.getToken(), cardToken, merchantChannel)).toJavaOptional())
				.orElse(null);
			
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).token(encryptedCardToken).build())
					.build();
	    case "-107":
	    case "-84":
	    case "-83":
	    case "-2014":
	    case "-2015":
	    case "-82":
	    case "-81":
	    case "-80":
	    case "-44":
	    case "-43":
	    case "-42":
	    case "-41":
	    case "-40":
	    case "-39":
	    case "-33":
	    case "-32":
	    case "-31":
	    case "-28":
	    case "-26":
	    case "-25":
	    case "-24":
	    case "-23":
	    case "-22":
	    case "-21":
	    case "-20":
	    case "-19":
	    case "-18":
	    case "-17":
	    case "-15":
	    case "-14":
	    case "-13":
	    case "-12":
	    case "-11":
	    case "-10":
	    case "-9":
	    case "-8":
	    case "-7":
	    case "-6":
	    case "-5":
	    case "-4":
	    case "-3":
	    case "-2":
	    case "-1":
	    case "9":
	    case "-87":
	    case "-88":
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.FAILED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.error(new RestException(CommonCode.REQUEST_INVALID))
					.build();
		default:
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.PENDING)
					.data(PaymentOperationData.builder().payment(payment).build())
					.error(new RestException(CommonCode.REQUEST_INVALID))
					.build();
		}
		AssertUtil.isTrue(Optional.ofNullable(response).map(FptPayResponse::getPaymentUrl).map(StringUtils::hasText).orElse(false), new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT));
		return PaymentOperation.<PaymentOperationData>builder()
				.result(PaymentOperationResult.REQUIRES_ACTION)
				.nextAction(NextAction.builder().type(ActionType.REDIRECT_TO_URL).url(response.getPaymentUrl()).build())
				.data(PaymentOperationData.builder().payment(payment).build())
				.build();
	}
	// @formatter:on

	@Override
	public PaymentOperation<PaymentOperationData> approve(FptPayIpnRequest ipnRequest) {
		// @formatter:off
		logger.info("[PaymentMethodHandler] Approve Request : FptPayIpnRequest[{}]", mixInMapper.apply(ipnRequest));
		AssertUtil.isTrue(validator.validate(ipnRequest).isEmpty(), "FptPay Ipn Request Not Valid");
		
		final Payment payment = paymentService.findById(ipnRequest.getOrder().getId());
		final Order order = orderService.findById(payment.getOrderId());
		final CardToken cardToken = cardTokenService.findById(payment.getAuthorizationId()).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND));
		final CoreChannel merchantChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		AssertUtil.isTrue(fptPayConnect.verify(ipnRequest), "Fpt Pay Ipn Request không hợp lệ.");

		switch (ipnRequest.getOrder().getStatus()) {
		case "SUCCESS":
			AssertUtil.isTrue(Optional.ofNullable(ipnRequest.getTxn()).map(FptPayTxn::getAmount).map(Long::valueOf).map(Long::longValue).orElse(-1l) == payment.getAmount().longValue(), "[FPT PAY] Số tiền không khớp, vui lòng kiểm tra lại.");
			payment.setCardBrand(Optional.ofNullable(ipnRequest.getPayment()).map(FptPayPayment::getCardBrand).orElse(null));
			payment.setRefId(Optional.ofNullable(ipnRequest.getTxn()).map(FptPayTxn::getCode).orElse(null));
			commandExecutorService.transactional().execute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				paymentCommander.doPersist(payment)
			);
			
			CardToken encryptedCardToken = Optional.ofNullable(ipnRequest)
				.map(FptPayIpnRequest::getToken)
				.flatMap(ipnToken -> Try.of(() -> encryptToken(ipnRequest.getToken(), cardToken, merchantChannel)).toJavaOptional())
				.orElse(null);
			
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).token(encryptedCardToken).build())
					.build();
		case "FAILURE":
			commandExecutorService.transactional().execute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED)
			);
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		default:
			break;
		}
		return PaymentOperation.<PaymentOperationData>builder()
				.result(PaymentOperationResult.PENDING)
				.data(PaymentOperationData.builder().payment(payment).build())
				.build();
		// @formatter:on
	}

	@Override
	public PaymentOperation<PaymentOperationData> result(FptPayCallbackRequest resultRequest) {
		// @formatter:off
		logger.info("[PaymentMethodHandler] Redirect Request : Data[{}]", mixInMapper.apply(resultRequest));
		AssertUtil.isTrue(validator.validate(resultRequest).isEmpty(), "ZaloPay Redirect Params Not Valid");
		final Payment payment = paymentService.findById(resultRequest.getOrderId());
		if (PaymentStatus.valueOf(payment.getStatus()) == PaymentStatus.APPROVED) {
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		}
		
		switch (Optional.ofNullable(resultRequest.getOrderStatus()).orElse("")) {
		case "SUCCESS":
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		case "FAILURE":
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.FAILED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		default:
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.PENDING)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		}
		// @formatter:on
	}

	@Override
	@SneakyThrows
	public PaymentOperation<PaymentOperationData> retrieve(Payment payment) {
		// @formatter:off
		logger.info("[PaymentMethodHandler] Retrieve Request : Id[{}]", payment.getId());
		final Order order = orderService.findById(payment.getOrderId());
		final CardToken cardToken = cardTokenService.findById(payment.getAuthorizationId()).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND));
		final CoreChannel merchantChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		
		PaymentOperation<PaymentOperationData> result = PaymentOperation.<PaymentOperationData>builder()
				.data(PaymentOperationData.builder().payment(payment).build())
				.build();
		
		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case AUTHORIZING:
		case PENDING:
			break;
		case APPROVED:
			result.setResult(PaymentOperationResult.SUCCEEDED);
			return result;
		case CREATED:
			result.setResult(PaymentOperationResult.INVALID);
			return result;
		case FAILED:
			result.setResult(PaymentOperationResult.FAILED);
			return result;
		default:
			result.setResult(PaymentOperationResult.PENDING);
			return result;
		}
		
		FptPayRetrieveResponse response = fptPayConnect.retrieve(payment.getParentId());
		
		switch (Optional.ofNullable(response).map(FptPayRetrieveResponse::getResult).map(FptPayResult::getCode).orElse("")) {
		case "200":
			AssertUtil.isTrue(Optional.ofNullable(response.getOrder()).map(FptPayOrder::getStatus).orElse("").equals("SUCCESS"), "[FPT PAY] Trạng thái giao dịch không hợp lệ.");
			AssertUtil.isTrue(Optional.ofNullable(response.getTxn()).map(FptPayTxn::getAmount).map(Long::valueOf).map(Long::longValue).orElse(-1l) == payment.getAmount().longValue(), "[FPT PAY] Số tiền không khớp, vui lòng kiểm tra lại.");
			payment.setCardBrand(Optional.ofNullable(response.getPayment()).map(FptPayPayment::getCardBrand).orElse(null));
			payment.setRefId(Optional.ofNullable(response.getTxn()).map(FptPayTxn::getCode).orElse(null));
			commandExecutorService.transactional().execute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				paymentCommander.doPersist(payment)
			);
			
			CardToken encryptedCardToken = Optional.ofNullable(response)
				.map(FptPayRetrieveResponse::getToken)
				.flatMap(ipnToken -> Try.of(() -> encryptToken(response.getToken(), cardToken, merchantChannel)).toJavaOptional())
				.orElse(null);
			
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).token(encryptedCardToken).build())
					.build();
		case "-61":
		case "-62":
		case "102":
		case "107":
		case "111":
		case "-107":
		case "-84":
		case "-83":
		case "-82":
		case "-44":
		case "-43":
		case "-42":
		case "-41":
		case "-40":
		case "-39":
		case "-33":
		case "-32":
		case "-31":
		case "-28":
		case "-26":
		case "-25":
		case "-24":
		case "-23":
		case "-22":
		case "-21":
		case "-20":
		case "-19":
		case "-18":
		case "-17":
		case "-15":
		case "-14":
		case "-13":
		case "-12":
		case "-11":
		case "-9":
		case "-8":
		case "-7":
		case "-6":
		case "-5":
		case "-4":
		case "-3":
		case "-1":
		case "9":
		case "500":
		case "502":
		case "-2014":
		case "-2015":
		case "-87":
		case "-88":
			commandExecutorService.transactional().execute(paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED));
			result.setResult(PaymentOperationResult.FAILED);
			return result;
		default:
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.PENDING)
					.build();
		}
		// @formatter:on
	}

	// @formatter:off
	protected CardToken retrieveToken(String decryptedToken, String customerId, CoreChannel merchantChannel) {
		try {
			CardToken cardToken = cardTokenService.findById(merchantChannel.getAuthenticator().decrypt(decryptedToken))
					.orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID));
			AssertUtil.isTrue(
					cardToken.getCustomerId().equals(customerId), 
					CommonCode.REQUEST_INVALID
			);
			AssertUtil.isTrue(
					cardToken.getTokenType() == TokenType.INTERNATIONAL_CARD_TOKEN, 
					CommonCode.REQUEST_INVALID
			);
			AssertUtil.isTrue(
					cardToken.getStatus() == CardTokenStatus.LINKED, 
					CommonCode.REQUEST_INVALID
			);
			AssertUtil.isTrue(
					merchantChannel.getConfig().isInternationalCardToken(), 
					CommonCode.FEATURE_NOT_AVAILABLE
			);
			AssertUtil.isTrue(
					cardToken.getChannel().equals(merchantChannel.getConfig().getChannel()), 
					CommonCode.REQUEST_INVALID
			);
			return cardToken;
		} catch (RestException e) {
			throw e;
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "Token thanh toán không hợp lệ.");
		}
	}
	// @formatter:on

	// @formatter:off
	protected CardToken initToken(String paymentId, String customerId, PaymentMethod paymentMethod, CoreChannel merchantChannel) {
		Date date = new Date();
		String cardDate = StringUtils.hasText(Optional.ofNullable(paymentMethod.getCard()).map(Card::getMonth).orElse(null)) && StringUtils.hasText(Optional.ofNullable(paymentMethod.getCard()).map(Card::getYear).orElse(null)) ? paymentMethod.getCard().getMonth() + paymentMethod.getCard().getYear().substring(2) : null;
		CardToken cardToken = new CardToken();
		cardToken.setPaymentId(paymentId);
		cardToken.setCustomerId(customerId);
		cardToken.setChannel(merchantChannel.getConfig().getChannel());
		cardToken.setBankIssue(BankIssue.FPT_PAY.name());
		cardToken.setAuthorizationId(BankIssue.FPT_PAY.name());
		cardToken.setTokenType(TokenType.INTERNATIONAL_CARD_TOKEN);
		cardToken.setStatus(CardTokenStatus.CREATED);
		cardToken.setCardNumber(maskCardNumber(paymentMethod.getCard().getNumber(), 6, 4));
		cardToken.setCardDate(cardDate);
		cardToken.setCreateDate(date);
		cardToken.setUpdateDate(date);
		
		commandExecutorService.transactional().execute(
				Commands.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		
		return cardToken;
	}
	// @formatter:on

	// @formatter:off
	protected CardToken encryptToken(FptPayToken tokenResult, CardToken cardToken, CoreChannel merchantChannel) {
		try {
			String value = Optional.ofNullable(tokenResult).map(FptPayToken::getValue).filter(StringUtils::hasText).orElseThrow(() -> new RuntimeException("Token value không tồn tại / hợp lệ"));
			cardToken.setToken(merchantChannel.getAuthenticator().encrypt(value));
			cardToken.setMerchantToken(merchantChannel.getAuthenticator().encrypt(cardToken.getId()));
			cardToken.setStatus(CardTokenStatus.LINKED);
			cardToken.setUpdateDate(new Date());
			cardToken.setCardScheme(Optional.ofNullable(tokenResult).map(FptPayToken::getCardBrand).orElse(null));
			cardToken.setCardBrand(Optional.ofNullable(tokenResult).map(FptPayToken::getCardBrand).orElse(null));
			cardToken.setBankCode(cardToken.getCardBrand());
			commandExecutorService.transactional().execute(
				Commands.withName("Persist CardToken[" + cardToken.getId() + "]").command(() -> {
					return cardTokenService.save(cardToken);
				})
			);
			return cardToken;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}
	// @formatter:on

	protected String getSignatureRawData(String paymentId, String channel,
			NapasAuthenticationScheme authenticationScheme) {
		return paymentId + channel + authenticationScheme.name();
	}

	/**
	 * Hàm mask số thẻ, giữ lại số đầu và số cuối (các ký tự ở giữa được thay bằng
	 * dấu '*')
	 *
	 * @param cardNumber    chuỗi số thẻ cần mask
	 * @param prefixVisible số ký tự đầu tiên cần hiển thị
	 * @param suffixVisible số ký tự cuối cùng cần hiển thị
	 * @return chuỗi số thẻ đã được mask
	 */
	public static String maskCardNumber(String cardNumber, int prefixVisible, int suffixVisible) {
		// Nếu chuỗi rỗng hoặc độ dài nhỏ hơn hoặc bằng tổng số ký tự hiển thị,
		// trả về chuỗi gốc vì không cần mask
		if (cardNumber == null || cardNumber.length() <= prefixVisible + suffixVisible) {
			return cardNumber;
		}

		// Lấy phần hiển thị ở đầu và cuối
		String prefix = cardNumber.substring(0, prefixVisible);
		String suffix = cardNumber.substring(cardNumber.length() - suffixVisible);

		// Tính số ký tự cần được thay bằng dấu *
		int maskLength = cardNumber.length() - prefixVisible - suffixVisible;

		// Xây dựng phần mask
		StringBuilder masked = new StringBuilder(prefix);
		for (int i = 0; i < maskLength; i++) {
			masked.append("*");
		}
		masked.append(suffix);

		return masked.toString();
	}

}
