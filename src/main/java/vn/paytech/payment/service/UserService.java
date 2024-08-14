package vn.paytech.payment.service;

import java.util.Optional;

import vn.paytech.payment.entity.User;

public interface UserService {
	
	Optional<User> findById(Long id);
	
	Optional<User> findByUserName(String userName);
	
}
