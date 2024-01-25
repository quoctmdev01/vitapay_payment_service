package vn.paytech.payment.repository;

import javax.transaction.Transactional;

import org.springframework.data.repository.PagingAndSortingRepository;

import vn.paytech.payment.entity.Routing;

/**
 * @paytech.vn
 */
@Transactional
public interface RoutingRepository  extends PagingAndSortingRepository<Routing, Integer> {

	Routing findByRouter(String router);
	
	Routing findByRouterAndChannel(String router, String channel);
}
