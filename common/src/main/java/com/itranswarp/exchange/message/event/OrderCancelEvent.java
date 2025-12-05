package com.itranswarp.exchange.message.event;

public class OrderCancelEvent extends AbstractEvent {
	
	private static final long serialVersionUID = 1L;

	public Long userId;
	
	public Long refOrderId;
	
	@Override
	public String toString() {
		return "OrderCancelEvent [sequencId=" + sequenceId + ", previousId=" + previousId + ", uniqueId=" + uniqueId
				+ ", refId=" + refId + ", createdAt=" + createdAt + ", userId=" + userId + ", refOrderId=" + refOrderId
				+ "]";
	}
}
