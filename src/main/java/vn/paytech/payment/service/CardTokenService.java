package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.repository.CardTokenRepository;

@Service
public class CardTokenService {

	@Autowired
	private CardTokenRepository cardTokenRepository;

	public Optional<CardToken> findById(String id) {
		return cardTokenRepository.findById(id);
	}

	public CardToken save(CardToken entity) {
		return cardTokenRepository.save(entity);
	}

	public Optional<CardToken> findCardToken(String id, String paymentId, String customerId,
			AuthenticatedChannel channel, TokenType tokenType, CardTokenStatus status) {
		return cardTokenRepository.findCardToken(id, paymentId, customerId, channel.name(), tokenType, status);
	}

	public List<SavedTokenVO> findSavedToken(String customerId, String authorizationId, AuthenticatedChannel channel, TokenType tokenType, CardTokenStatus status) {
		return cardTokenRepository.findSavedToken(customerId, authorizationId, channel.name(), tokenType.name(), status.name()).stream()
				.map(SavedTokenVO::new).collect(Collectors.toList());
	}

	@Transactional
	public int updateCardTokenStatus(String id, CardTokenStatus status, CardTokenStatus currentStatus,
			Date updateDate) {
		return cardTokenRepository.updateCardTokenStatus(id, status, currentStatus, updateDate);
	}

}
