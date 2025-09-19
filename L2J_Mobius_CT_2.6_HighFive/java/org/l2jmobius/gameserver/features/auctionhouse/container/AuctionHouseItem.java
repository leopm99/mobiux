package org.l2jmobius.gameserver.features.auctionhouse.container;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.logging.Logger;

import org.l2jmobius.commons.database.DatabaseFactory;
import org.l2jmobius.gameserver.model.World;
import org.l2jmobius.gameserver.model.actor.Player;
import org.l2jmobius.gameserver.model.item.enums.ItemLocation;
import org.l2jmobius.gameserver.model.item.enums.ItemProcessType;
import org.l2jmobius.gameserver.model.item.instance.Item;
import org.l2jmobius.gameserver.model.itemcontainer.ItemContainer;

/**
 * An ItemContainer to store items of a character that are in the auction house (escrow).
 * @author GodFather
 */
public class AuctionHouseItem extends ItemContainer
{
	// NOTAS DE ADAPTAÇÃO:
	// - CORREÇÃO 3: Adicionada a declaração do objeto LOGGER e corrigida a sintaxe da chamada
	// do método .warn() para o padrão SLF4J, que é usado pelo L2JMobius.
	
	private static final Logger LOGGER = Logger.getLogger(AuctionHouseItem.class.getName());
	
	private final int _ownerId;
	
	public AuctionHouseItem(int objectId)
	{
		_ownerId = objectId;
	}
	
	@Override
	public String getName()
	{
		return "AuctionHouse";
	}
	
	@Override
	public Player getOwner()
	{
		return null; // This is a virtual container, not directly attached to a loaded Player.
	}
	
	@Override
	public ItemLocation getBaseLocation()
	{
		return ItemLocation.AUCTION;
	}
	
	@Override
	protected void addItem(Item item)
	{
		super.addItem(item);
		item.setItemLocation(getBaseLocation());
	}
	
	@Override
	public void updateDatabase()
	{
		for (Item item : getItems())
		{
			if (item != null)
			{
				item.updateDatabase(true);
			}
		}
	}
	
	@Override
	public void restore()
	{
		try (Connection con = DatabaseFactory.getConnection();
			PreparedStatement statement = con.prepareStatement("SELECT object_id, item_id, count, enchant_level, loc, loc_data, custom_type1, custom_type2, mana_left, time FROM items WHERE owner_id=? AND loc=?"))
		{
			statement.setInt(1, getOwnerId());
			statement.setString(2, getBaseLocation().name());
			try (ResultSet rset = statement.executeQuery())
			{
				Item item;
				while (rset.next())
				{
					item = Item.restoreFromDb(getOwnerId(), rset);
					if (item == null)
					{
						continue;
					}
					
					World.getInstance().addObject(item);
					
					final Player owner = getOwner() != null ? getOwner().asPlayer() : null;
					if (item.isStackable() && (getItemByItemId(item.getId()) != null))
					{
						addItem(ItemProcessType.RESTORE, item, owner, null);
					}
					else
					{
						addItem(item);
					}
				}
			}
		}
		catch (Exception e)
		{
			LOGGER.warning("Could not restore AuctionHouseItem container for owner {}: " + String.valueOf(getOwnerId()));
		}
	}
	
	@Override
	public int getOwnerId()
	{
		return _ownerId;
	}
}