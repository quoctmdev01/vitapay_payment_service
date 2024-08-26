package vn.paytech.payment.service.facade.payment.zalopay.execute;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.JsonProcessingException;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.ZaloPayPaymentOutboxEventService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.zalopay.connect.ZaloPayConnect;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnData;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnRequest;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnResponse;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnResponses;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayResultData;
import vn.paytech.payment.utils.AssertUtil;

@RequiredArgsConstructor
@Component
public class ZaloPayPaymentExecutor extends DefaultPaymentProcessor {

	private static final Logger logger = LoggerFactory.getLogger(ZaloPayPaymentExecutor.class);

	protected final ZaloPayConnect zaloPayConnect;
	protected final ZaloPayPaymentOutboxEventService zaloPayPaymentOutboxEventService;

	protected Properties zalopayGatewayCodeProps;

	@PostConstruct
	protected void init() throws Exception {
		zalopayGatewayCodeProps = PropertiesLoaderUtils.loadProperties(new EncodedResource(
				new ClassPathResource("connect/zalopay/zalopay-gateway-code.properties"), StandardCharsets.UTF_8));
	}

	// ------------------- APPROVE -------------------

	public String result(ZaloPayResultData resultData) throws Exception {
		Order order = null;
		Transaction transaction = null;
		Payment payment = null;
		CoreChannel coreChannel = null;

		try {
			// @formatter:off
			logger.info("[ZaloPay] Redirect Data : {}", resultData);
			AssertUtil.isTrue(validator.validate(resultData).isEmpty(), "ZaloPay Redirect Params Not Valid");
			payment = paymentService.findById(resultData.getId());
			transaction = transactionService.findById(payment.getId());
			order = orderService.findById(payment.getOrderId());
			coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
			coreChannel.setOrder(order);
			coreChannel.setPayment(payment);
			coreChannel.setTransaction(transaction);
			
			if (PaymentStatus.valueOf(payment.getStatus()) == PaymentStatus.APPROVED || Optional.ofNullable(resultData.getStatus()).orElse(0) == 1) {
				return socketServiceClient.generateRedirectUrl(coreChannel, PaymentResultCode.OK, "Giao dịch thành công.");
			}
			return socketServiceClient.generateRedirectUrl(coreChannel, PaymentResultCode.PENDING, "Giao dịch đang được xử lý.");
			// @formatter:on
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return DEFAULT_REDIRECT_URL;
		}
	}

	public ZaloPayIpnResponse approve(String id, ZaloPayIpnRequest ipnRequest) throws Exception {
		logger.info("[ZaloPay] Ipn Request : {}", ipnRequest);
		ZaloPayIpnData ipnData = null;
		try {
			// @formatter:off
			AssertUtil.isTrue(validator.validate(ipnRequest).isEmpty(), "ZaloPay Ipn Request Not Valid");
			AssertUtil.isTrue(StringUtils.hasText(id), "ZaloPay Ipn Id Not Valid");
			ipnData = mapper.readValue(ipnRequest.getData(), ZaloPayIpnData.class);
			AssertUtil.isTrue(validator.validate(ipnData).isEmpty(), "ZaloPay Ipn Data Not Valid");
			// @formatter:on
		} catch (RestException e) {
			return ZaloPayIpnResponses.failure(e.getMessage());
		} catch (Exception e) {
			return ZaloPayIpnResponses.failure();
		}
		commandExecutorService.asyncExecute(doApproveZaloIpnData(id, ipnData));
		return ZaloPayIpnResponses.ok();
	}

	public void approve(String id, ZaloPayIpnData ipnData) {
		logger.info("[ZaloPay] Ipn Data : {}", ipnData);
		// @formatter:off - Definitial
		Order order = null;
		Payment payment = null;
		Transaction parentTransaction = null;
		CoreChannel coreChannel = null;
		List<Transaction> childTransactions = null;
		List<Invoice> invoices = null;
		Optional<ZaloPayPaymentOutboxEvent> outboxEvent = null;
		// @formatter:on

		// @formatter:off - Init
		try {
			payment = paymentService.findById(id);
			order = orderService.findById(payment.getOrderId());
			parentTransaction = transactionService.findById(payment.getId());
			childTransactions = transactionService.findByParentId(parentTransaction.getId());
			coreChannel = coreChannelFactory.createCoreChannel(order);
			coreChannel.setTransaction(parentTransaction);
			coreChannel.setPayment(payment);
			AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.CREATED.name()), "Trạng thái của Payment không hợp lệ.");
			commandExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.PENDING)
			);
			AssertUtil.isTrue(zaloPayConnect.verifyIpnData(ipnData, order, payment), "ZaloPay Ipn Data không hợp lệ.");
			outboxEvent = Optional.ofNullable(ipnData)
								.flatMap(data -> 
									Optional.of(data).map(ZaloPayIpnData::getItem).map(i -> {
										try {
											return mapper.readValue(i, String[].class);
										} catch (JsonProcessingException e) {
											e.printStackTrace();
										}
										return null;
									})
									.filter(s -> s.length == 1)
									.map(s -> s[0])
								)
								.flatMap(zaloPayPaymentOutboxEventService::findById);
			payment.setParentId(Optional.of(ipnData).map(ZaloPayIpnData::getZpTransId).map(String::valueOf).orElseThrow(() -> new RestException(ProviderCode.PROVIDER_RESPONSE_ERROR, "Không thể thấy zpTransId ZaloPay")));
			payment.setTransTime(Optional.of(ipnData).map(ZaloPayIpnData::getAppTime).map(Date::new).orElseThrow(() -> new RestException(ProviderCode.PROVIDER_RESPONSE_ERROR, "Không thể thấy Trans Time ZaloPay")));
			invoices = executePayment(order, payment, parentTransaction, childTransactions);
		} catch (Exception e) {
			commandExecutorService.asyncExecute(
					doRedirectUser(coreChannel, PaymentResultCode.PENDING, "Giao dịch đang chờ xử lý.")
			);
			logger.error(e.getMessage(), e);
			return;
		}
		// @formatter:on

		// @formatter:off - Ipn & Pay Bill
		commandExecutorService.transactionalAsyncExecute(
				doDeleteZaloPayPaymentOutboxEvent(outboxEvent)
		);
		
		
		try {
			postPaymentSuccess(order, payment, invoices, coreChannel);
			commandExecutorService.asyncExecute(
					doRedirectUser(coreChannel, PaymentResultCode.OK, "Giao dịch thành công.")
			);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.asyncExecute(
					doRedirectUser(coreChannel, PaymentResultCode.PENDING, "Giao dịch đang chờ xử lý.")
			);
		}
		// @formatter:on
	}

	protected String getMessage(Number gatewayCode) {
		return getMessage(String.valueOf(gatewayCode));
	}

	protected String getMessage(String gatewayCode) {
		return zalopayGatewayCodeProps.getProperty(gatewayCode);
	}

	protected NamedCommand<?> doApproveZaloIpnData(String id, ZaloPayIpnData ipnData) {
		return Command.withName("[ZALOPAY IPN] Do Approve").command(() -> {
			approve(id, ipnData);
			return null;
		});
	}

	protected NamedCommand<?> doDeleteZaloPayPaymentOutboxEvent(Optional<ZaloPayPaymentOutboxEvent> outboxEvent) {
		return outboxEvent.map(this::doDeleteZaloPayPaymentOutboxEvent)
				.orElse(Command.skip("Delete ZaloPayPaymentOutboxEvent"));
	}

	protected NamedCommand<Void> doDeleteZaloPayPaymentOutboxEvent(ZaloPayPaymentOutboxEvent outboxEvent) {
		return Command.withName("Delete ZaloPayPaymentOutboxEven[" + outboxEvent.getId() + "]").command(() -> {
			zaloPayPaymentOutboxEventService.deleteOutboxEvent(outboxEvent.getId());
			return null;
		});
	}

}
