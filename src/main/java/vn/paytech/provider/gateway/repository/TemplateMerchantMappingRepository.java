package vn.paytech.provider.gateway.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.provider.gateway.entity.TemplateMerchantMapping;


@Repository
public interface TemplateMerchantMappingRepository extends JpaRepository<TemplateMerchantMapping, Long> {
	List<TemplateMerchantMapping> findByMerchantNameAndStatusAndStartTimeBeforeAndEndTimeAfter(String merchantName,
            String status,
            LocalDateTime startTimeBefore,
            LocalDateTime endTimeAfter);

	List<TemplateMerchantMapping> findByMerchantNameAndStartTimeBeforeAndEndTimeAfter(String merchantName,
			LocalDateTime startTimeBefore, LocalDateTime endTimeAfter);
}

