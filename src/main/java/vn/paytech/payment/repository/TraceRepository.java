package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Trace;

@Repository
@Transactional
public interface TraceRepository  extends JpaRepository<Trace, String> {

	public boolean existsByRequestTraceIdAndRequestChannel(String traceId, String channel);

	public Optional<Trace> findByRequestTraceId(String requestTraceId);

}
