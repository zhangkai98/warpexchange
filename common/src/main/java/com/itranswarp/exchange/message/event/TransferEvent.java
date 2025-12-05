package com.itranswarp.exchange.message.event;

import java.math.BigDecimal;

import com.itranswarp.exchange.enums.AssetEnum;

/**
 * Transfer between users.
 */
public class TransferEvent extends AbstractEvent {
	
	private static final long serialVersionUID = 1L;
	
	public Long fromUserId;
	public Long toUserId;
	public AssetEnum asset;
	public BigDecimal amount;
	// sufficient means check balance enough or not
	public boolean sufficient;
	
	@Override
	public String toString() {
		return "TransferEvent [sequenceId=" + sequenceId + ", previousId=" + previousId + ", uniqueId=" + uniqueId
				+ ", refId=" + refId + ", createdAt=" + createdAt + ", fromUserId=" + fromUserId + ", toUserId="
				+ toUserId + ", asset=" + asset + ", amount=" + amount + ", sufficient=" + sufficient + "]";
	}
}
