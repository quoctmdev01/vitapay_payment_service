package vn.paytech.provider.gateway.service;

import java.util.List;

import vn.paytech.provider.gateway.entity.ProductPrice;

public interface ProductPriceService {
    List<ProductPrice> getAllProductPrices();
    ProductPrice getProductPriceById(Long id);
    ProductPrice saveProductPrice(ProductPrice productPrice);
    void deleteProductPrice(Long id);
    // Các phương thức service khác nếu cần
}

