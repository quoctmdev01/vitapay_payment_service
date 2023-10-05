package vn.paytech.payment.repository;

import java.util.Date;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, String> {

	@Query(value = "SELECT i FROM Invoice i WHERE (:billId IS NULL OR i.billId = :billId) AND (:orderId IS NULL OR i.orderId = :orderId) AND (:status IS NULL OR i.status = :status)")
	Optional<Invoice> findInvoice(String billId, String orderId, String status);

	@Modifying
	@Query(value = "UPDATE Invoice i SET i.status = :status, i.updateDate = :updateDate WHERE i.id = :id AND i.status != :status")
	int updateInvoiceStatus(String id, String status, Date updateDate);

	@Modifying
	@Query(value = "UPDATE Invoice i SET i.status = :status, i.updateDate = :updateDate WHERE i.id = :id AND i.status = :currentStatus")
	int updateInvoiceStatus(String id, String status, String currentStatus, Date updateDate);

}
