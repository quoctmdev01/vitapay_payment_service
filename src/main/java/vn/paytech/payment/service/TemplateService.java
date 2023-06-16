package vn.paytech.payment.service;

import java.util.List;

import vn.paytech.payment.entity.Template;


public interface TemplateService {
    List<Template> getAllTemplates();

    Template getTemplateById(Long id);

    Template createTemplate(Template template);

    Template updateTemplate(Template template);

    void deleteTemplate(Long id);
}
