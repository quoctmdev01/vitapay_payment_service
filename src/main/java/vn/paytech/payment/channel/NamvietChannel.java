/**
 * 
 */
package vn.paytech.payment.channel;

import java.security.NoSuchAlgorithmException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;

/**
 * @author paytechdev
 *
 */
@Component
@Scope("prototype")
public class NamvietChannel extends CoreChannel {

	private static final Logger log = LoggerFactory.getLogger(NamvietChannel.class);

	@Override
	public void pushNotify(String errorCode, String errorMessage)
			throws JsonProcessingException, NoSuchAlgorithmException {
	}

	@Override
	public void approve() throws JsonProcessingException, NoSuchAlgorithmException {
		log.info("Channel %s Approved", AuthenticatedChannel.NAMVIET.name());
	}

	@Override
	public void ipn() throws Exception {
		log.info("Channel %s Ipn", AuthenticatedChannel.NAMVIET.name());
	}

}
