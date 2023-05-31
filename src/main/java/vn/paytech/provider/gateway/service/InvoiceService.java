package vn.paytech.provider.gateway.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.Invoice;
import vn.paytech.provider.gateway.repository.InvoiceRepository;

@Service
public class InvoiceService {
	@Autowired
	InvoiceRepository invoiceRepository;

	public Invoice save(Invoice invoice) {
		return invoiceRepository.save(invoice);
	}
	
}
