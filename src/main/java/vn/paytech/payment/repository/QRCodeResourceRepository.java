package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.QRCodeResource;

public interface QRCodeResourceRepository extends JpaRepository<QRCodeResource, String> {

	@Query(value = "SELECT q FROM QRCodeResource q WHERE (:paymentId IS NULL OR q.paymentId = :paymentId) AND (:resourceId IS NULL OR q.resourceId = :resourceId)")
	Optional<QRCodeResource> findQRCodeResource(String paymentId, String resourceId);
	
}
