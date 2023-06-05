package vn.paytech.provider.gateway.service;

import vn.paytech.provider.gateway.entity.User;

public interface UserService {
	User findByUserName(String userName);
}
