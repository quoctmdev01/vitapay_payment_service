package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.User;

@Repository
@Transactional
public interface UserRepository extends JpaRepository<User, String> {
	
	@Query("SELECT u FROM User u WHERE UPPER(u.userName) = UPPER(?1)")
	public Optional<User> findByUserName(String userName);
}
