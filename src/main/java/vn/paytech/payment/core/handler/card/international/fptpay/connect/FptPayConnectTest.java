package vn.paytech.payment.core.handler.card.international.fptpay.connect;

import java.util.Optional;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request.FtpPayRequestParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.response.FptPayResponse;
import vn.paytech.payment.core.payment_method.Card;
import vn.paytech.payment.exception.RestException;

@Primary
@Component
public class FptPayConnectTest extends FptPayConnect {

	public FptPayConnectTest(RestTemplate restTemplate, ObjectMapper mapper) {
		super(restTemplate, mapper);
	}

	@Override
	public FptPayResponse init(FtpPayRequestParam param) {
		try {
			String number = Optional.ofNullable(param.getCard()).map(Card::getNumber).orElse("");
			if (number.startsWith("40000000000090")) {
				return FptPayResponse.builder().result(FptPayResult.builder().code("-" + number.substring(number.length() - 2)).build()).build();
			}
			if (number.startsWith("40000000000080")) {
				return FptPayResponse.builder().result(FptPayResult.builder().code(number.substring(number.length() - 2)).build()).build();
			}
			if (number.startsWith("4000000000007")) {
				return FptPayResponse.builder().result(FptPayResult.builder().code(number.substring(number.length() - 3)).build()).build();
			}
			if (number.startsWith("4000000000006")) {
				return FptPayResponse.builder().result(FptPayResult.builder().code("-" + number.substring(number.length() - 3)).build()).build();
			}
			if (number.startsWith("400000000000500")) {
				return FptPayResponse.builder().result(FptPayResult.builder().code(number.substring(number.length() - 1)).build()).build();
			}
			if (number.startsWith("400000000000400")) {
				return FptPayResponse.builder().result(FptPayResult.builder().code("-" + number.substring(number.length() - 1)).build()).build();
			}
		} catch (Exception e) {
			throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Giả lập lỗi");
		}

		return super.init(param);
	}

}
