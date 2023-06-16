package vn.paytech.payment.service;

import vn.paytech.payment.entity.User;

public interface UserService {
	User findByUserName(String userName);
}
