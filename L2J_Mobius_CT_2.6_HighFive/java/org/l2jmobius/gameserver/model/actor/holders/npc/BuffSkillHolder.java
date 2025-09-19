package org.l2jmobius.gameserver.model.actor.holders.npc;

/**
 * A container used for schemes buffer.
 */
public class BuffSkillHolder
{
	private final int _id;
	private final int _level;
	private final int _premiumLevel;
	private final int _price;
	private final String _type;
	private final String _description;
	
	public BuffSkillHolder(int id, int level, int premiumLevel, int price, String type, String description)
	{
		_id = id;
		_level = level;
		_premiumLevel = premiumLevel;
		_price = price;
		_type = type;
		_description = description;
	}
	
	public int getId()
	{
		return _id;
	}
	
	public int getLevel()
	{
		return _level;
	}
	
	public int getPremiumLevel()
	{
		return _premiumLevel;
	}
	
	public int getPrice()
	{
		return _price;
	}
	
	public String getType()
	{
		return _type;
	}
	
	public String getDescription()
	{
		return _description;
	}
}