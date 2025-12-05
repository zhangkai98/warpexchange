package com.itranswarp.exchange.sequencer;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.stereotype.Component;

import com.itranswarp.exchange.message.event.AbstractEvent;
import com.itranswarp.exchange.messaging.MessageConsumer;
import com.itranswarp.exchange.messaging.MessageProducer;
import com.itranswarp.exchange.messaging.MessageTypes;
import com.itranswarp.exchange.messaging.Messaging;
import com.itranswarp.exchange.messaging.MessagingFactory;
import com.itranswarp.exchange.support.LoggerSupport;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Sequence events
 */
@Component
public class SequenceService extends LoggerSupport implements CommonErrorHandler {
	
	private static final String GROUP_ID = "SequencerGroup";
	
	@Autowired
	private SequenceHandler sequenceHandler;
	
	@Autowired
	private MessagingFactory messagingFactory;
	
	@Autowired
	private MessageTypes messsageTypes;
	
	private MessageProducer<AbstractEvent> messageProducer;
	
	private AtomicLong sequence;
	private Thread jobThread;
	private volatile boolean running;
	
	@PostConstruct
	public void init() {
		Thread thread = new Thread(() -> {
			logger.info("start sequence job...");
			
			try {
				// TODO: try get global DB lock:
				// while (!hasLock()) { sleep(10000); }
				this.messageProducer = this.messagingFactory.createMessageProducer(Messaging.Topic.TRADE,
						AbstractEvent.class);
				
				// find max event id:
				this.sequence = new AtomicLong(this.sequenceHandler.getMaxSequenceId());
				
				// initialize consumer:
				logger.info("create message consumer for {}...", getClass().getName());
				// share same group id:
				MessageConsumer consumer = this.messagingFactory.createBatchMessageListener(Messaging.Topic.SEQUENCE,
						GROUP_ID, this::processMessages, this);
				// start running:
				this.running = true;
				while (running) {
					if (crash) {
						logger.error("SequenceService in crash state, exiting loop.");
						break;
					}
					
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						logger.info("jobThread interrupted, exiting loop.");
						break;
					}
				}
				// close message consumer:
				logger.info("close message consumer for {}...", getClass().getName());
				consumer.stop();
				
				// 去掉System.exit(1);
				logger.info("sequence service job thread exiting gracefully");
			} catch (Throwable t) {
				logger.error("Unhandled exception in sequence job thread.", t);
				panic();
			}
		}, "SequenceService-JobThread");
		this.jobThread = thread;
		this.jobThread.start();
	}
	
	@PreDestroy
	public void shutdown() {
		logger.info("shutdown sequence sevice...");
		running = false;
		if (jobThread != null) {
			jobThread.interrupt();
			try {
				jobThread.join(5000);
			} catch (InterruptedException e) {
				logger.error("interrupt job thread failed", e);
			}
			jobThread = null;
		}
	}
	
	private volatile boolean crash = false;
	
	/**
	 * Message consumer error handler
	 */
	@Override
	public void handleBatch(Exception thrownException, ConsumerRecords<?, ?> data, Consumer<?, ?> consumer,
			MessageListenerContainer container, Runnable invokeListener) {
		logger.error("batch error!", thrownException);
		panic();
	}
	
	public void sendMessages(List<AbstractEvent> messages) {
		this.messageProducer.sendMessages(messages);
	}
	
	private synchronized void processMessages(List<AbstractEvent> messages) {
		if (!running || crash) {
			panic();
			return;
		}
		if (logger.isInfoEnabled()) {
			logger.info("do sequence for {} messages...", messages.size());
		}
		long start = System.currentTimeMillis();
		List<AbstractEvent> sequenced = null;
		try {
			sequenced = this.sequenceHandler.sequenceMessages(this.messsageTypes, this.sequence, messages);
		} catch (Throwable e) {
			logger.error("exception when do sequence", e);
			// 去掉shutdown();
			panic();
			throw new Error(e);
		}
		
		if (logger.isInfoEnabled()) {
			long end = System.currentTimeMillis();
			logger.info("sequence {} messages in {} ms. current sequence id: {}", messages.size(), (end - start),
					this.sequence);
		}
		sendMessages(sequenced);
	}
	
	private void panic() {
		// add code here:
		if (crash) {
			return; // 已经panic过，避免重复
		}
		logger.error("SequenceService panic! Stopping service...");
		
		this.crash = true;
		this.running = false;
		
		// 去掉System.exit(1)，让线程优雅关闭：
		if (jobThread != null) {
			jobThread.interrupt();
			try {
				jobThread.join(5000); // 等待最多5秒
			} catch (InterruptedException e) {
				logger.warn("waitting jobThread interrupted", e);
			}
		}
		
		// 抛出异常，让主线程SpringApplication.run退出
		throw new IllegalStateException("SequenceService panic: trading-sequencer is unusable");
	}	
}
