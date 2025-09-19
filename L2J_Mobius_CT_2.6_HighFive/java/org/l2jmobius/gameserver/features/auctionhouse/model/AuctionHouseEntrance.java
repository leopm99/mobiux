package org.l2jmobius.gameserver.features.auctionhouse.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single category/entrance in the Auction House.
 */
public class AuctionHouseEntrance
{
	private final int _topId;
	private final String _name;
	private final String _category;
	private final List<AuctionHouseEntranceItem> _items = new ArrayList<>();
	
	public AuctionHouseEntrance(int topId, String name, String category)
	{
		_topId = topId;
		_name = name;
		_category = category;
	}
	
	public int getTopId()
	{
		return _topId;
	}
	
	public String getTopName()
	{
		return _name;
	}
	
	public String getCategory()
	{
		return _category;
	}
	
	public List<AuctionHouseEntranceItem> getItems()
	{
		return _items;
	}
	
	// MÉTODO ADICIONADO PARA CORRIGIR O ERRO
	public void addItem(AuctionHouseEntranceItem item)
	{
		_items.add(item);
	}
}