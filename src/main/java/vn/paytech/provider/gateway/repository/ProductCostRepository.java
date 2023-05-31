package vn.paytech.provider.gateway.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.provider.gateway.entity.ProductCost;

@Repository
public interface ProductCostRepository extends JpaRepository<ProductCost, Long> {
	List<ProductCost> findByProviderCodeAndProductCode(String providerCode, String productCode);
}
