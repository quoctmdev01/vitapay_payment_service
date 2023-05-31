package vn.paytech.provider.gateway.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.Trace;

@Repository
@Transactional
public interface TraceRepository  extends JpaRepository<Trace, String> {

	public boolean existsByRequestTraceIdAndRequestChannel(String traceId, String channel);

	public Optional<Trace> findByRequestTraceId(String requestTraceId);

}
