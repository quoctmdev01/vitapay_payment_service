package vn.paytech.payment.controller;

import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.common.JCode.CommonCode;

@CrossOrigin
@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1 + "/merchants")
public class ConfigController extends BaseController {

	@Autowired
	private CoreChannelFactory coreChannelFactory;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/{id}/refresh", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> create(
			@PathVariable long id,
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "timestamp", required = true) long timestamp,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature) throws Exception {
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(Math.abs(new Date().getTime() - timestamp) < 60000, "Timestamp không hợp lệ.");
		AssertUtil.isTrue(coreChannel.getAuthenticator().isVerifyRequest(getRawData(traceId, timestamp, channel), signature), "Chữ ký không hợp lệ.");
		AssertUtil.isTrue(coreChannel.isAdmin(), CommonCode.ACCESS_DENY);
		coreChannelFactory.refreshMerchantConfig(id);
		return response(CommonCode.OK);
	}
	// @formatter:on
	
	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/refresh", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> refresh(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "timestamp", required = true) long timestamp,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature) throws Exception {
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(Math.abs(new Date().getTime() - timestamp) < 60000, "Timestamp không hợp lệ.");
		AssertUtil.isTrue(coreChannel.getAuthenticator().isVerifyRequest(getRawData(traceId, timestamp, channel), signature), "Chữ ký không hợp lệ.");
		AssertUtil.isTrue(coreChannel.isAdmin(), CommonCode.ACCESS_DENY);
		coreChannelFactory.refreshMerchantConfigs();
		return response(CommonCode.OK);
	}
	// @formatter:on

	protected String getRawData(String traceId, long timestamp, String channel) {
		return String.format("%s|%s|%s", traceId, timestamp, channel);
	}
}
