package vn.paytech.payment.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.TemplateSetting;
import vn.paytech.payment.repository.TemplateSettingRepository;
import vn.paytech.payment.service.TemplateSettingService;

import java.util.List;

@Service
public class TemplateSettingServiceImpl implements TemplateSettingService {
    private final TemplateSettingRepository templateSettingRepository;

    @Autowired
    public TemplateSettingServiceImpl(TemplateSettingRepository templateSettingRepository) {
        this.templateSettingRepository = templateSettingRepository;
    }

    @Override
    public List<TemplateSetting> getAllTemplateSettings() {
        return templateSettingRepository.findAll();
    }

    @Override
    public TemplateSetting saveTemplateSetting(TemplateSetting templateSetting) {
        return templateSettingRepository.save(templateSetting);
    }

    @Override
    public TemplateSetting getTemplateSettingById(Long id) {
        return templateSettingRepository.findById(id).orElse(null);
    }

    @Override
    public void deleteTemplateSettingById(Long id) {
        templateSettingRepository.deleteById(id);
    }
    
    public List<TemplateSetting> findTemplateSettingsByConditions(Long templateId, String paymentMethod, Long amount) {
        return templateSettingRepository.findByTemplateIdAndPaymentMethodAndMinAmountLessThanEqualAndMaxAmountGreaterThanEqual(
                templateId, paymentMethod, amount, amount);
    }
}

