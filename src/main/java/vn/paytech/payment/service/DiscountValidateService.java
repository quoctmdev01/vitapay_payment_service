package vn.paytech.payment.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.MerchantCode;
import vn.paytech.payment.entity.DiscountValidate;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.repository.DiscountValidateRepository;

@Service
public class DiscountValidateService {
	
	private final DiscountValidateRepository discountValidateRepository;

    @Autowired
    public DiscountValidateService(DiscountValidateRepository discountValidateRepository) {
        this.discountValidateRepository = discountValidateRepository;
    }

    public List<DiscountValidate> getAllDiscountValidates() {
        return discountValidateRepository.findAll();
    }

    public DiscountValidate getDiscountValidateById(Long id) {
    	Optional<DiscountValidate> discountValidateOptional = discountValidateRepository.findById(id);
        return discountValidateOptional.orElseThrow(() -> new RestException(MerchantCode.GIFTCODE_NOTFOUND));
    }

    public DiscountValidate saveDiscountValidate(DiscountValidate discountValidate) {
        return discountValidateRepository.save(discountValidate);
    }

    public void deleteDiscountValidate(Long id) {
        discountValidateRepository.deleteById(id);
    }
    
    public List<DiscountValidate> getDiscountValidatesByProviderNameAndChannelAndStatus(String providerName, String channel, String status) {
        return discountValidateRepository.findByProviderNameAndChannelAndStatus(providerName, channel, status);
    }
    
    public List<DiscountValidate> getDiscountValidatesByChannelAndStatus(String channel, String status) {
        return discountValidateRepository.findByChannelAndStatus(channel, status);
    }
}
