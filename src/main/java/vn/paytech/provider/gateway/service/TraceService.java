package vn.paytech.provider.gateway.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.Trace;
import vn.paytech.provider.gateway.repository.TraceRepository;

@Service
public class TraceService {
	@Autowired
	private TraceRepository traceRepository;
	
	public boolean existsByRequestTraceIdAndRequestChannel(String traceId, String channel) {
		return traceRepository.existsByRequestTraceIdAndRequestChannel(traceId, channel);
	}

	public Trace save(Trace trace) {
		return traceRepository.save(trace);
	}
	
	public Optional<Trace> findByRequestTraceId(String requestTraceId) {
		return traceRepository.findByRequestTraceId(requestTraceId);
	}
}
