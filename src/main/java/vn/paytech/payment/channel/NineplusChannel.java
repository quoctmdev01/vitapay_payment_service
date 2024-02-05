/**
 * 
 */
package vn.paytech.payment.channel;

import java.security.NoSuchAlgorithmException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.service.PaymentService;

/**
 * @author paytechdev
 *
 */
@Component
@Scope("prototype")
public class NineplusChannel extends CoreChannel {

	private static final Logger log = LoggerFactory.getLogger(NineplusChannel.class);

	@Autowired
	PaymentService paymentService;

	@Value("${mypoint.enableRedirect:false}")
	private boolean enableRedirect;

	@Override
	public void approve() throws JsonProcessingException, NoSuchAlgorithmException {
		log.info("[NINEPLUS CORE CHANNEL] Skip Approve.");
	}

	@Override
	public void ipn() throws Exception {
		log.info("[MYPOINT CHANNEL] Skip Ipn.");
	}

	@Override
	public void pushNotify(String errorCode, String errorMessage)
			throws JsonProcessingException, NoSuchAlgorithmException {
		log.info("[NINEPLUS CORE CHANNEL] Skip push notify.");
	}

	@Override
	public boolean isEnableRedirect() {
		return enableRedirect;
	}

}
