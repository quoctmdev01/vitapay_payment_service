package vn.paytech.payment.service;

import java.util.Date;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.common.JConstants.InvoiceStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.exception.SaveDataException;
import vn.paytech.payment.repository.InvoiceRepository;

@Service
@Slf4j
public class InvoiceService {

	@Autowired
	private InvoiceRepository invoiceRepository;

	public Invoice save(Invoice invoice) {
		try {
			return invoiceRepository.save(invoice);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu invoice: " + e.getMessage(), e);
			throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
		}
	}

	public Optional<Invoice> findInvoice(String billId, String orderId, String status) {
		return invoiceRepository.findInvoice(billId, orderId, status);
	}
	
	@Transactional
	public int updateInvoiceStatus(String id, InvoiceStatus status, Date updateDate) {
		return invoiceRepository.updateInvoiceStatus(id, status.name(), updateDate);
	}

	@Transactional
	public int updateInvoiceStatus(String id, InvoiceStatus status, InvoiceStatus currentStatus, Date updateDate) {
		return invoiceRepository.updateInvoiceStatus(id, status.name(), currentStatus.name(), updateDate);
	}

}
