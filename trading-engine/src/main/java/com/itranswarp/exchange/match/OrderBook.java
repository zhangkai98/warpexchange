package com.itranswarp.exchange.match;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map.Entry;
import java.util.TreeMap;

import com.itranswarp.exchange.bean.OrderBookItemBean;
import com.itranswarp.exchange.enums.Direction;
import com.itranswarp.exchange.model.trade.OrderEntity;

public class OrderBook {
	
	public final Direction direction;
	public final TreeMap<OrderKey, OrderEntity> book;
	
	public OrderBook(Direction direction) {
		this.direction = direction;
		this.book = new TreeMap<>(direction == Direction.BUY ? SORT_BUY : SORT_SELL);
	}
	
	public OrderEntity getFirst() {
		return this.book.isEmpty() ? null : this.book.firstEntry().getValue();
	}
	
	public boolean remove(OrderEntity order) {
		return this.book.remove(new OrderKey(order.sequenceId, order.price)) != null;
	}
	
	public boolean add(OrderEntity order) {
		return this.book.put(new OrderKey(order.sequenceId, order.price), order) == null;
	}
	
	public boolean exist(OrderEntity order) {
		return this.book.containsKey(new OrderKey(order.sequenceId, order.price));
	}
	
	public int size() {
		return this.book.size();
	}
	
	// 返回一个列表，每个item是该价位对应的累计未成交量
	public List<OrderBookItemBean> getOrderBook(int maxDepth) { // maxDepth不是指定红黑树深度，而是指定多少种价格
		List<OrderBookItemBean> items = new ArrayList<>(maxDepth);
		OrderBookItemBean prevItem = null; // 临时记录”当前正在累加的价格层“
		for (OrderKey key : this.book.keySet()) {
			OrderEntity order = this.book.get(key);
			if (prevItem == null) {
				prevItem = new OrderBookItemBean(order.price, order.unfilledQuantity);
				items.add(prevItem);
			} else {
				if (order.price.compareTo(prevItem.price) == 0) {
					prevItem.addQuantity(order.unfilledQuantity);
				} else {
					if (items.size() >= maxDepth) {
						break;
					}
					prevItem = new OrderBookItemBean(order.price, order.unfilledQuantity);
					items.add(prevItem);
				}
			}
		}
		return items;
	}
	
	@Override
	public String toString() {
		if (this.book.isEmpty()) {
			return "(empty)";
		}
		List<String> orders = new ArrayList<>(10);
		for (Entry<OrderKey, OrderEntity> entry :this.book.entrySet()) {
			OrderEntity order = entry.getValue();
			orders.add("  " + order.price + " " + order.unfilledQuantity + " " + order.toString());
		}
		// 显示逻辑和业务逻辑有区别，通常买卖盘都是从高到底显示
		if (direction == Direction.SELL) {
			Collections.reverse(orders);
		}
		return String.join("\n", orders);
	}
	
	private static final Comparator<OrderKey> SORT_SELL = new Comparator<>() {
		@Override
		public int compare(OrderKey o1, OrderKey o2) {
			// 价格低在前:
			int cmp = o1.price().compareTo(o2.price());
			// 时间早在前:
			return cmp == 0 ? Long.compare(o1.sequenceId(), o2.sequenceId()) : cmp;
		}
	};
	
	private static final Comparator<OrderKey> SORT_BUY = new Comparator<>() {
		@Override
		public int compare(OrderKey o1, OrderKey o2) {
			// 价格高在前:
			int cmp = o2.price().compareTo(o1.price());
			// 时间早在前:
			return cmp == 0 ? Long.compare(o1.sequenceId(), o2.sequenceId()) : cmp;
		}
	};
}
