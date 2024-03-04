package vn.paytech.payment.service.connect;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.napas.NapasIpnData;
import vn.paytech.payment.io.napas.NapasRetrieveResponse;

@Primary
@Service
public class NapasConnectTest extends NapasConnect {

	private static final Logger logger = LoggerFactory.getLogger(NapasConnectTest.class);

	@Override
	protected void postVerifyIpnRequest(NapasIpnData ipnData, NapasPayment payment) {
		switch (payment.getCustomerId()) {
		case "0944108691":
			try {
				ipnData.getTokenResult().setResult("FAILURE");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108692":
			try {
				ipnData.getTokenResult().setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108663":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("INSUFFICIENT_FUNDS");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108693":
			try {
				ipnData.getPaymentResult().setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108694":
			try {
				ipnData.getPaymentResult().setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108695":
		case "0377369544":
		case "0962855290":
		case "0927382922":
			try {
				ipnData.getPaymentResult().setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108005":
			throw new RestException(CommonCode.SYSTEM_ERROR);
		case "0944108006":
			throw new RestException(CommonCode.SYSTEM_ERROR);
		case "0944108007":
			try {
				ipnData.getPaymentResult().setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108008":
			try {
				ipnData.getPaymentResult().setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944107001":
		case "0931661670":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("INSUFFICIENT_FUNDS");
				ipnData.getPaymentResult().getResponse()
						.setMessage("Transaction is declined. Insufficient fund to make payment.");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944107002":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("LOCKED_CARD");
				ipnData.getPaymentResult().getResponse()
						.setMessage("Transaction is declined. Your card/account is locked");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108001":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("EXPIRED_CARD");
				ipnData.getPaymentResult().getResponse().setMessage("Card has expired");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108002":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("PENDING_FOR_CARDVER");
				ipnData.getPaymentResult().getResponse().setMessage("Card information has not been verified");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108003":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("UNREGISTERED_CARD");
				ipnData.getPaymentResult().getResponse().setMessage(
						"You have not been registered for online payment service. Please contact your bank.");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944107003":
			try {
				ipnData.getPaymentResult().setResult("FAILURE");
				ipnData.getPaymentResult().getResponse().setGatewayCode("TRANSACTION_BELOW_LIMIT");
				ipnData.getPaymentResult().getResponse()
						.setMessage("Transaction value does not meet minimum limit set by bank");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0944108004":
			try {
				ipnData.getPaymentResult().setResult("ERROR");
				ipnData.getPaymentResult().getResponse().setGatewayCode("BANK_ERROR");
				ipnData.getPaymentResult().getResponse().setMessage("Bank system/communication error");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		default:
			break;
		}
	}

	@Override
	protected void postRetrieve(NapasRetrieveResponse response, NapasPayment payment) {
		switch (payment.getCustomerId()) {
		case "0944108008":
		case "0927382922":
			try {
				response.setResult("FAILURE");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		case "0377369544":
			try {
				response.setResult("PENDING");
			} catch (Exception e) {
				logger.info("Giả lập thất bại.");
			}
			break;
		default:
			break;
		}
	}

}
