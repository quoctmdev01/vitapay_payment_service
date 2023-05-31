package vn.paytech.provider.gateway.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.provider.gateway.entity.TemplateSetting;


@Repository
public interface TemplateSettingRepository extends JpaRepository<TemplateSetting, Long> {
	List<TemplateSetting> findByTemplateIdAndPaymentMethodAndMinAmountLessThanEqualAndMaxAmountGreaterThanEqualAndStatus(
            Long templateId, String paymentMethod, Long minAmount, Long maxAmount, String status);
}
