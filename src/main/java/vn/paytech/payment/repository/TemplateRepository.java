package vn.paytech.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.entity.Template;


@Repository
public interface TemplateRepository extends JpaRepository<Template, Long> {
}

