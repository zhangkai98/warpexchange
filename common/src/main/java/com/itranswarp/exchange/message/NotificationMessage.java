package com.itranswarp.exchange.message;

public class NotificationMessage extends AbstractMessage {

	private static final long serialVersionUID = 1L;
	
	public String type;
	
	public Long userId;
	
	public Object data;
}
