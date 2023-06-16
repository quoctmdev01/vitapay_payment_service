package vn.paytech.payment.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import vn.paytech.payment.entity.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, String> {

}
