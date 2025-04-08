package vn.paytech.payment.service.facade.payment;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.commander.InvoiceCommander;
import vn.paytech.payment.service.commander.OrderCommander;
import vn.paytech.payment.service.commander.PaymentCommander;
import vn.paytech.payment.service.promotion.CorePromotion;

@Service
public class PayoutProcessor {

	private static final Logger logger = LoggerFactory.getLogger(PayoutProcessor.class);

	@Autowired
	protected OrderService orderService;
	
	@Autowired
	protected OrderCommander orderCommander;
	
	@Autowired
	protected CommandExecutorService commandExecutorService;
	
	@Autowired
	protected PaymentCommander paymentCommander;
	
	@Autowired
	protected InvoiceCommander invoiceCommander;
	
	@Value("${payment.module.approvePromotions:false}")
	protected boolean approvePromotions;
	
	/**
	 * Gạch hóa đơn và ipn cho merchant
	 */
	public void payout(Order order, Payment payment, List<Invoice> invoices, CoreChannel coreChannel) {
		if(order.getAvailableOn().before(new Date())) {
			logger.warn("[PAYOUT] Overdue");
			commandExecutorService.transactional().execute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.OVERDUE)
			);
			return;
		}
		logger.info("[PAYOUT] Start");
		commandExecutorService.transactional().execute(
				orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING)
		);
		// @formatter:off
		commandExecutorService.execute(
				doApproveVoucher(coreChannel),
				invoiceCommander.doApproveInvoices(invoices, payment)
		);
		
		commandExecutorService.execute(
				doIpn(coreChannel)
		);
		// @formatter:on
	}
	
	protected NamedCommand<Void> doIpn(CoreChannel channelOrder) {
		// @formatter:off
		return Commands.withName("Channel " + channelOrder.getConfig().getChannel() + " ipn.").command(() -> {
			try {
				channelOrder.doIpn();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getConfig().getChannel() + " ipn xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}
	
	protected NamedCommand<?> doApproveVoucher(CoreChannel coreChannel) {
		// @formatter:off
		return Optional.ofNullable(coreChannel)
				.map(CoreChannel::getCorePromotion)
				.map(CorePromotion::getPromotions)
				.map(List::isEmpty)
				.map(x -> !x)
				.orElse(false) && approvePromotions ? 
			Commands.withName("Approve Vouchers : Size[" + coreChannel.getCorePromotion().getPromotions().size() + "]").command(() -> {
				try {
					coreChannel.getCorePromotion().doApprove();
				} catch (Exception e) {
					logger.error(e.getMessage(), e);
					throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi approve promotion.");
				}
				return null;
			}) : Commands.skip("Approve Vouchers");
		// @formatter:on
	}

}
