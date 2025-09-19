package org.l2jmobius.gameserver.features.auctionhouse.model;

import org.l2jmobius.gameserver.model.item.instance.Item;

public class AuctionHouseEntranceItem
{
	private final int _topId;
	private final int _charId;
	private final int _objectId;
	private final Item _item;
	private int _quantity;
	private final long _price;
	private final long _endTime;
	private volatile boolean _isRemoved = false;
	
	public AuctionHouseEntranceItem(int topId, int charId, Item item, int quantity, long price, long endTime)
	{
		_topId = topId;
		_charId = charId;
		_objectId = item.getObjectId();
		_item = item;
		_quantity = quantity;
		_price = price;
		_endTime = endTime;
	}
	
	/**
	 * @param topId
	 * @param charId
	 * @param objectId
	 * @param item
	 * @param quantity
	 * @param salePrice
	 * @param endTime
	 */
	public AuctionHouseEntranceItem(int topId, int charId, int objectId, Item item, int quantity, long salePrice, long endTime)
	{
		_topId = topId;
		_charId = charId;
		_objectId = item.getObjectId();
		_item = item;
		_quantity = quantity;
		_price = salePrice;
		_endTime = endTime;
	}
	
	public void setQuantity(int count)
	{
		_quantity = count;
	}
	
	public int getTopId()
	{
		return _topId;
	}
	
	public int getCharId()
	{
		return _charId;
	}
	
	public int getObjectId()
	{
		return _objectId;
	}
	
	public Item getItemInstance()
	{
		return _item;
	}
	
	public int getQuantity()
	{
		return _quantity;
	}
	
	public long getPrice()
	{
		return _price;
	}
	
	public long getEndTime()
	{
		return _endTime;
	}
	
	public String getRemainingTimeString()
	{
		final long diffTime = _endTime - System.currentTimeMillis();
		if (diffTime < (60 * 60 * 1000))
		{
			return (int) (diffTime / 60000) + " Minutes";
		}
		if (diffTime < (24 * 60 * 60 * 1000))
		{
			return (int) (diffTime / 3600000) + " Hours";
		}
		
		return (int) (diffTime / 86400000) + " Days";
	}
	
	public void setIsRemoved(boolean val)
	{
		_isRemoved = val;
	}
	
	public boolean isRemoved()
	{
		return _isRemoved;
	}
}