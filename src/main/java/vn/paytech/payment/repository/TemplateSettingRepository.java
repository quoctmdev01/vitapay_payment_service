package vn.paytech.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.entity.TemplateSetting;


@Repository
public interface TemplateSettingRepository extends JpaRepository<TemplateSetting, Long> {
	List<TemplateSetting> findByTemplateIdAndPaymentMethodAndMinAmountLessThanEqualAndMaxAmountGreaterThanEqual(
            Long templateId, String paymentMethod, Long minAmount, Long maxAmount);
}
