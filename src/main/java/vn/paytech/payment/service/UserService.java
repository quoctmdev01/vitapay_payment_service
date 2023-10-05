package vn.paytech.payment.service;

import java.util.Optional;

import vn.paytech.payment.entity.User;

public interface UserService {
	
	Optional<User> findByUserName(String userName);
	
}
