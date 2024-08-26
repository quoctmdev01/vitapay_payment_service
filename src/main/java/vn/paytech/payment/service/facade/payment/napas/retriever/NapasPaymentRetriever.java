package vn.paytech.payment.service.facade.payment.napas.retriever;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.napas.NapasError;
import vn.paytech.payment.io.napas.NapasRetrieveResponse;
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.napas.connect.NapasConnect;
import vn.paytech.payment.utils.AssertUtil;

@RequiredArgsConstructor
@Component
public class NapasPaymentRetriever extends DefaultPaymentProcessor {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentRetriever.class);

	protected final NapasConnect napasConnect;
	protected final NapasPaymentService napasPaymentService;

	@Value("${napas.selfVerify:true}")
	protected boolean enableSelfVerify;

	@Value("${payment.module.approvePromotions:false}")
	protected boolean approvePromotions;

	protected DateFormat formatter;

	@PostConstruct
	protected void init() {
		formatter = new SimpleDateFormat("YYYY/MM/DD HH:mm:ss");
	}

	// ------------------- APPROVE -------------------

	public void retrieve(NapasPaymentOutboxData outboxData) throws Exception {
		logger.info("[START] => INQUIRY PAYMENT : {}", outboxData.getId());
		// @formatter:off - Define
		Order order = null;
		Transaction parentTransaction = null;
		Payment payment = null;
		NapasPayment napasPayment = null;
		CoreChannel coreChannel = null;
		// @formatter:on

		// @formatter:off - Init
		payment = paymentService.findById(outboxData.getId());
		napasPayment = napasPaymentService.findById(payment.getId()).orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND, "Không tìm thấy thông tin giao dịch Napas."));
		parentTransaction = transactionService.findById(payment.getId());
		order = orderService.findById(payment.getOrderId());
		coreChannel = coreChannelFactory.createCoreChannel(order);
		coreChannel.setTransaction(parentTransaction);
		coreChannel.setPayment(payment);
		// @formatter:on

		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case CREATED:
		case PENDING:
			// @formatter:off - Retrieve Result
			List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
			NapasRetrieveResponse response = napasConnect.retrieve(napasPayment);
			try {
				retrieveNapasRetrieveResponse(response, parentTransaction, payment, napasPayment);
			} catch (FailureResultRestException e) {
//				commandExecutorService.transactionalExecute(
//						doUnlockVoucher(coreChannel),
//						paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
//						paymentCommander.doPersistPayment(payment),
//						paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED)
//				);
				logger.error(e.getMessage(), e);
				return;
			}
			commandExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.PENDING)
			);
			for (Transaction transaction : childTransactions) {
				transaction.setBankCode(parentTransaction.getBankCode());
			}
			// @formatter:on

			// EXECUTE PAYMENT
			List<Invoice> invoices = executePayment(order, payment, parentTransaction, childTransactions);
			commandExecutorService.transactionalExecute(doPersistNapasPayment(napasPayment));
			// PAY BILL
			try {
				postPaymentSuccess(order, payment, invoices, coreChannel);
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
			}
		default:
			logger.info("Payment[{}] status [{}] -> Done.", payment.getId(), payment.getStatus());
		}
	}

	// ------------------- FUNCTION -------------------

	protected void retrieveNapasRetrieveResponse(NapasRetrieveResponse response, Transaction parentTransaction,
			Payment payment, NapasPayment napasPayment) {
		AssertUtil.isTrue(response != null, ProviderCode.PROVIDER_CONNECT_TIMEOUT);

		try {
			String responseCode = response.getResponse() != null ? response.getResponse().getGatewayCode()
					: response.getError().getCause();
			String responseMessage = response.getResponse() != null ? response.getResponse().getMessage()
					: response.getError().getExplanation();
			payment.setResponseCode(responseCode);
			payment.setResponseMessage(responseMessage);
			payment.setCardBrand(response.getSourceOfFunds().getProvided().getCard().getBrand());
			payment.setCardNumber(response.getSourceOfFunds().getProvided().getCard().getBrand());
			payment.setCardScheme(response.getSourceOfFunds().getProvided().getCard().getScheme());
			payment.setBankAccountName(response.getSourceOfFunds().getProvided().getCard().getNameOnCard());

			napasPayment.setIpnRespCode(responseCode);
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin responseCode, responseMessage từ napas.");
			logger.error(e.getMessage(), e);
		}

		try {
			payment.setRefId(response.getTransaction().getId());
			napasPayment.setIpnRespTxn(response.getTransaction().getId());
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin refId từ napas.");
			logger.error(e.getMessage(), e);
		}

		try {
			payment.setBankCode(response.getSourceOfFunds().getProvided().getCard().getBrand());
			napasPayment.setBankCode(payment.getBankCode());
			parentTransaction.setBankCode(payment.getBankCode());
			payment.setCardNumber(response.getSourceOfFunds().getProvided().getCard().getNumber());
			payment.setTransTime(response.getTransaction().getAcquirer().getDate() != null
					? formatter.parse(response.getTransaction().getAcquirer().getDate())
					: null);
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin từ napas.");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off
		switch (response.getResult()) {
		case "SUCCESS":
			AssertUtil.isTrue(
					response.getTransaction().getAmount().compareTo(payment.getAmount()) == 0,
					ProviderCode.PROVIDER_RESPONSE_ERROR, 
					"Lệch số tiền thanh toán."
			);
			break;
		case "FAILURE":
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
		case "ERROR":
			Optional.ofNullable(response.getError()).map(NapasError::getCause).filter("TRANSACTION_NOT_FOUND"::equals).ifPresent(
				s -> {
					throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
				}
			);
		default:
			throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT);
		}
		
		// @formatter:on
	}

	// ------------------- COMMANDS ------------------

	protected NamedCommand<Void> doPersistNapasPayment(NapasPayment payment) {
		return Command.withName("Persist NapasPayment").command(() -> {
			napasPaymentService.save(payment);
			return null;
		});
	}

}
