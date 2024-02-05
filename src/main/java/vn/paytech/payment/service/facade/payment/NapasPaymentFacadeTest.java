package vn.paytech.payment.service.facade.payment;

import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.security.ChannelAuthenticatorService;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.NapasPaymentOutboxEventService;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.NapasRoutingService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.connect.NapasConnect;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;

@Primary
@Service
public class NapasPaymentFacadeTest extends NapasPaymentFacade {

	public NapasPaymentFacadeTest(NapasConnect napasConnect, OrderService orderService, PaymentService paymentService,
			NapasPaymentService napasPaymentService, TransactionService transactionService, UserService userService,
			CardTokenService cardTokenService, MerchantService merchantService, PromotionService promotionService,
			NapasRoutingService napasRoutingService, NapasPaymentOutboxEventService napasPaymentOutboxEventService,
			OrderRequestAuthenticatorService orderRequestAuthenticatorService, PaymentFeeFacade paymentFeeFacade,
			PaymentServiceClient paymentServiceClient, SocketServiceClient socketServiceClient,
			CoreChannelFactory coreChannelFactory, ApplicationContext applicationContext,
			ChannelAuthenticatorService authenticatorService, CommandExecutorService commandExecutorService,
			OrderCommander orderCommander, PaymentCommander paymentCommander, InvoiceCommander invoiceCommander,
			RedisTemplate<String, String> redisTemplate, ObjectMapper mapper, Tracer tracer) {
		super(napasConnect, orderService, paymentService, napasPaymentService, transactionService, userService,
				cardTokenService, merchantService, promotionService, napasRoutingService,
				napasPaymentOutboxEventService, orderRequestAuthenticatorService, paymentFeeFacade,
				paymentServiceClient, socketServiceClient, coreChannelFactory, applicationContext, authenticatorService,
				commandExecutorService, orderCommander, paymentCommander, invoiceCommander, redisTemplate, mapper,
				tracer);
	}

	@Override
	protected NamedCommand<Void> doIpnOrderChannel(CoreChannel channelOrder) {
		return Command.withName("Channel " + channelOrder.getName() + " ipn.").command(() -> {
			switch (channelOrder.getOrder().getCustomerId()) {
			case "0944107005":
				throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
			default:
				break;
			}

			try {
				channelOrder.doIpn();
			} catch (Exception e) {
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			return null;
		});
	}
}
