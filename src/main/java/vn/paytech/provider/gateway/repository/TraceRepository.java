package vn.paytech.provider.gateway.repository;

import java.util.Optional;

import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.Trace;


@Transactional
public interface TraceRepository  extends PagingAndSortingRepository<Trace, String> {

	public boolean existsByRequestTraceIdAndRequestChannel(String traceId, String channel);

	public Optional<Trace> findByRequestTraceId(String requestTraceId);

}
