package vn.paytech.provider.gateway.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import vn.paytech.provider.gateway.entity.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, String> {

}
