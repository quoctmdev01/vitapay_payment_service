package vn.paytech.provider.gateway.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.provider.gateway.entity.Template;


@Repository
public interface TemplateRepository extends JpaRepository<Template, Long> {
}

