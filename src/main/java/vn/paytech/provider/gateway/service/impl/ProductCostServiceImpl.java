package vn.paytech.provider.gateway.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.ProductCost;
import vn.paytech.provider.gateway.repository.ProductCostRepository;
import vn.paytech.provider.gateway.service.ProductCostService;

import java.util.List;
import java.util.Optional;

@Service
public class ProductCostServiceImpl implements ProductCostService {

    private final ProductCostRepository productCostRepository;

    @Autowired
    public ProductCostServiceImpl(ProductCostRepository productCostRepository) {
        this.productCostRepository = productCostRepository;
    }

    @Override
    public List<ProductCost> getAllProductCosts() {
        return productCostRepository.findAll();
    }

    @Override
    public ProductCost getProductCostById(Long id) {
        Optional<ProductCost> productCostOptional = productCostRepository.findById(id);
        return productCostOptional.orElse(null);
    }

    @Override
    public ProductCost saveProductCost(ProductCost productCost) {
        return productCostRepository.save(productCost);
    }

    @Override
    public void deleteProductCost(Long id) {
        productCostRepository.deleteById(id);
    }

	@Override
	public List<ProductCost> findByProviderCodeAndProductCode(String providerCode, String productCode) {
		return productCostRepository.findByProviderCodeAndProductCode(providerCode, productCode);
	}
}
