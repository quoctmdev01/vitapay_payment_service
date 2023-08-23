package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.repository.QRCodeResourceRepository;

@Service
public class QRCodeResourceService {

	@Autowired
	private QRCodeResourceRepository qrCodeResourceRepository;

	public Optional<QRCodeResource> findById(String id) {
		return qrCodeResourceRepository.findById(id);
	}
	
	public Optional<QRCodeResource> findQRCodeResource(String paymentId, String resourceId) {
		return qrCodeResourceRepository.findQRCodeResource(paymentId, resourceId);
	}

	public QRCodeResource save(QRCodeResource entity) {
		return qrCodeResourceRepository.save(entity);
	}

}
