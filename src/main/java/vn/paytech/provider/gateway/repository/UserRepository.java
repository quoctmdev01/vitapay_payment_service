package vn.paytech.provider.gateway.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.User;

@Repository
@Transactional
public interface UserRepository extends JpaRepository<User, String> {
	
	@Query("SELECT u FROM User u WHERE UPPER(u.userName) = ?1")
	public User findByUserName(String userName);
}
