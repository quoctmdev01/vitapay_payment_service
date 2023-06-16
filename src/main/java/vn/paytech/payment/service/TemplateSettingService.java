package vn.paytech.payment.service;

import java.util.List;

import vn.paytech.payment.entity.TemplateSetting;


public interface TemplateSettingService {
    List<TemplateSetting> getAllTemplateSettings();
    TemplateSetting saveTemplateSetting(TemplateSetting templateSetting);
    TemplateSetting getTemplateSettingById(Long id);
    void deleteTemplateSettingById(Long id);
    List<TemplateSetting> findTemplateSettingsByConditions(Long templateId, String paymentMethod, Long amount);
}

