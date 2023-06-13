package vn.paytech.provider.gateway.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.entity.Invoice;
import vn.paytech.provider.gateway.exception.SaveDataException;
import vn.paytech.provider.gateway.repository.InvoiceRepository;

@Service
@Slf4j
public class InvoiceService {
	@Autowired
	InvoiceRepository invoiceRepository;

	public Invoice save(Invoice invoice) {
		try {
			return invoiceRepository.save(invoice);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu invoice: " + e.getMessage(), e);
	        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
		}
	}
	
}
