package vn.paytech.provider.gateway.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.ProductPrice;
import vn.paytech.provider.gateway.repository.ProductPriceRepository;
import vn.paytech.provider.gateway.service.ProductPriceService;

import java.util.List;

@Service
public class ProductPriceServiceImpl implements ProductPriceService {

    private final ProductPriceRepository productPriceRepository;

    @Autowired
    public ProductPriceServiceImpl(ProductPriceRepository productPriceRepository) {
        this.productPriceRepository = productPriceRepository;
    }

    @Override
    public List<ProductPrice> getAllProductPrices() {
        return productPriceRepository.findAll();
    }

    @Override
    public ProductPrice getProductPriceById(Long id) {
        return productPriceRepository.findById(id).orElse(null);
    }

    @Override
    public ProductPrice saveProductPrice(ProductPrice productPrice) {
        return productPriceRepository.save(productPrice);
    }

    @Override
    public void deleteProductPrice(Long id) {
        productPriceRepository.deleteById(id);
    }

    // Các phương thức service khác nếu cần
}

