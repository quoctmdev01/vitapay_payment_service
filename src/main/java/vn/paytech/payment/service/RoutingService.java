/**
 * 
 */
package vn.paytech.payment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.Routing;
import vn.paytech.payment.repository.RoutingRepository;

/**
 * @author paytechdev
 *
 */
@Service
public class RoutingService {
	private static final Logger log = LoggerFactory.getLogger(RoutingService.class);
	
	@Autowired
	private RoutingRepository routingRepository;
	
	public RoutingService() {
		
	}
	
	public Routing findByRouting(String router) {
		return routingRepository.findByRouter(router);
	}
	
	public Routing findByRoutingAndChannel(String router, String channel) {
		return routingRepository.findByRouterAndChannel(router, channel);
	}
	
}
