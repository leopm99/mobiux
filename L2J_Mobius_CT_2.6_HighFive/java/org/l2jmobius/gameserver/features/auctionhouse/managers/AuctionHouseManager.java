package org.l2jmobius.gameserver.features.auctionhouse.managers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.l2jmobius.commons.database.DatabaseFactory;
import org.l2jmobius.gameserver.features.auctionhouse.container.AuctionHouseItem;
import org.l2jmobius.gameserver.features.auctionhouse.model.AuctionHouseEntrance;
import org.l2jmobius.gameserver.features.auctionhouse.model.AuctionHouseEntranceItem;
import org.l2jmobius.gameserver.features.auctionhouse.model.HouseItem;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionHouse;
import org.l2jmobius.gameserver.managers.MailManager;
import org.l2jmobius.gameserver.model.Message;
import org.l2jmobius.gameserver.model.StatSet;
import org.l2jmobius.gameserver.model.World;
import org.l2jmobius.gameserver.model.WorldObject;
import org.l2jmobius.gameserver.model.actor.Player;
import org.l2jmobius.gameserver.model.actor.enums.player.PrivateStoreType;
import org.l2jmobius.gameserver.model.item.ItemTemplate;
import org.l2jmobius.gameserver.model.item.enums.ItemProcessType;
import org.l2jmobius.gameserver.model.item.instance.Item;
import org.l2jmobius.gameserver.model.item.type.CrystalType;
import org.l2jmobius.gameserver.model.itemcontainer.Inventory;
import org.l2jmobius.gameserver.model.itemcontainer.ItemContainer;
import org.l2jmobius.gameserver.model.itemcontainer.Mail;
import org.l2jmobius.gameserver.model.stats.Stat;
import org.l2jmobius.gameserver.model.stats.functions.FuncTemplate;
import org.l2jmobius.gameserver.network.SystemMessageId;
import org.l2jmobius.gameserver.network.enums.MessageSenderType;

public class AuctionHouseManager
{
	private static final Logger LOGGER = Logger.getLogger(AuctionHouseManager.class.getName());
	@SuppressWarnings("unused")
	private static final DecimalFormat DECIMAL_FORMATTER = new DecimalFormat("#,##0");
	
	private final Map<Integer, AuctionHouseEntrance> _entrancesById = new ConcurrentHashMap<>();
	private final Map<String, List<Integer>> _entrancesByCategory = new TreeMap<>();
	private final Map<Integer, AuctionHouseItem> _containersByCharId = new ConcurrentHashMap<>();
	
	protected AuctionHouseManager()
	{
		load();
	}
	
	public void load()
	{
		_entrancesById.clear();
		_entrancesByCategory.clear();
		_containersByCharId.clear();
		AuctionHouse.generateEntrances(_entrancesById);
		int itemCount = 0;
		for (HouseItem auctionData : loadItemsFromDb())
		{
			_containersByCharId.computeIfAbsent(auctionData.getOwnerId(), k ->
			{
				final AuctionHouseItem container = new AuctionHouseItem(k);
				container.restore();
				return container;
			});
			final WorldObject object = World.getInstance().findObject(auctionData.getItemId());
			if (!(object instanceof Item))
			{
				LOGGER.warning("[AuctionHouse] Item with objectId " + auctionData.getItemId() + " exists in auction_house but not in items table. Skipping.");
				continue;
			}
			final Item item = (Item) object;
			final AuctionHouse entranceEnum = AuctionHouse.getEntranceFromItem(item);
			final AuctionHouseEntrance entrance = _entrancesById.get(entranceEnum.getTopId());
			entrance.addItem(new AuctionHouseEntranceItem(entrance.getTopId(), auctionData.getOwnerId(), item, auctionData.getCount(), auctionData.getSalePrice(), auctionData.getExpirationTime()));
			itemCount++;
		}
		LOGGER.info("[AuctionHouseManager] Loaded " + itemCount + " items on sale.");
		for (AuctionHouseEntrance rank : _entrancesById.values())
		{
			_entrancesByCategory.computeIfAbsent(rank.getCategory(), k -> new ArrayList<>()).add(rank.getTopId());
		}
	}
	
	private List<HouseItem> loadItemsFromDb()
	{
		final List<HouseItem> items = new ArrayList<>();
		try (Connection con = DatabaseFactory.getConnection();
			PreparedStatement statement = con.prepareStatement("SELECT * FROM auction_house");
			ResultSet rset = statement.executeQuery())
		{
			while (rset.next())
			{
				items.add(new HouseItem(rset.getInt("ownerId"), rset.getInt("itemId"), rset.getInt("count"), rset.getLong("sale_price"), rset.getLong("expiration_time")));
			}
		}
		catch (Exception e)
		{
			LOGGER.severe("[AuctionHouseManager] Could not load items from auction_house table: " + e.getMessage());
		}
		return items;
	}
	
	// MÉTODOS DE CONSULTA DE DADOS
	
	public Map<String, List<Integer>> getCategories()
	{
		return _entrancesByCategory;
	}
	
	public AuctionHouseEntrance getEntrance(int id)
	{
		return _entrancesById.get(id);
	}
	
	public List<AuctionHouseEntranceItem> getItems(StatSet params)
	{
		final int topId = params.getInt("topId", -1);
		final String category = params.getString("category", null);
		final String rank = params.getString("rank", "All");
		final String search = params.getString("search", "");
		final String order = params.getString("order", "NameAsc");
		
		final List<AuctionHouseEntranceItem> initialItems = new ArrayList<>();
		if (topId > -1)
		{
			if (_entrancesById.containsKey(topId))
			{
				initialItems.addAll(_entrancesById.get(topId).getItems());
			}
		}
		else if (category != null)
		{
			if (_entrancesByCategory.containsKey(category))
			{
				_entrancesByCategory.get(category).forEach(id -> initialItems.addAll(_entrancesById.get(id).getItems()));
			}
		}
		else
		{
			_entrancesById.values().forEach(e -> initialItems.addAll(e.getItems()));
		}
		
		final List<AuctionHouseEntranceItem> filteredItems = initialItems.stream().filter(item ->
		{
			if (item.isRemoved() || (item.getEndTime() < System.currentTimeMillis()))
			{
				return false;
			}
			final ItemTemplate template = item.getItemInstance().getTemplate();
			boolean rankMatch = filterByRank(template, rank);
			boolean searchMatch = search.isEmpty() || template.getName().toLowerCase().contains(search);
			return rankMatch && searchMatch;
		}).collect(Collectors.toList());
		
		filteredItems.sort(getComparator(order));
		return filteredItems;
	}
	
	public AuctionHouseEntranceItem getAuction(int itemObjectId)
	{
		return _entrancesById.values().stream().flatMap(e -> e.getItems().stream()).filter(i -> (i.getObjectId() == itemObjectId) && !i.isRemoved()).findFirst().orElse(null);
	}
	
	public List<AuctionHouseEntranceItem> getPlayerAuctions(Player player)
	{
		return _entrancesById.values().stream().flatMap(e -> e.getItems().stream()).filter(i -> (i.getCharId() == player.getObjectId()) && !i.isRemoved()).collect(Collectors.toList());
	}
	
	public List<Item> getPlayerSellableItems(Player player)
	{
		return player.getInventory().getItems().stream().filter(item -> !item.isEquipped() && item.isSellable() && item.isTradeable() && (item.getId() != Inventory.ADENA_ID) && ((player.getSummon() == null) || (item.getObjectId() != player.getSummon().getControlObjectId()))).collect(Collectors.toList());
	}
	
	// MÉTODOS DE AÇÃO (LÓGICA DE NEGÓCIOS)
	
	public synchronized void createNewAuction(Player activeChar, StatSet set)
	{
		if (activeChar.isProcessingTransaction() || (activeChar.getPrivateStoreType() != PrivateStoreType.NONE) || activeChar.isJailed())
		{
			activeChar.sendMessage("You cannot create an auction at this time.");
			return;
		}
		
		final int itemId = set.getInt("itemId", 0);
		final long quantity = set.getLong("quantity", 0);
		final long salePrice = set.getLong("saleprice", 0);
		final int duration = set.getInt("duration", 1);
		
		if ((itemId <= 0) || (quantity <= 0) || (salePrice <= 0) || (duration <= 0))
		{
			activeChar.sendMessage("Invalid auction data provided.");
			return;
		}
		
		final Item item = activeChar.getInventory().getItemByObjectId(itemId);
		if ((item == null) || (item.getCount() < quantity) || !item.isTradeable())
		{
			activeChar.sendMessage("The item you are trying to sell is not available or the quantity is incorrect.");
			return;
		}
		
		if (getPlayerAuctions(activeChar).size() >= 10)
		{
			activeChar.sendMessage("You have reached the maximum number of auctions (10).");
			return;
		}
		
		final long saleFee = (long) Math.max(1000, quantity * salePrice * duration * 0.01); // Exemplo: Taxa de 1%
		if (activeChar.getAdena() < saleFee)
		{
			activeChar.sendMessage("You do not have enough adena to pay the auction fee.");
			return;
		}
		
		if (!activeChar.reduceAdena(ItemProcessType.AUCTION, saleFee, activeChar, true))
		{
			activeChar.sendMessage("The auction fee could not be paid.");
			return;
		}
		
		final AuctionHouseItem container = _containersByCharId.computeIfAbsent(activeChar.getObjectId(), k -> new AuctionHouseItem(k));
		final Item newItem = activeChar.getInventory().transferItem(ItemProcessType.AUCTION, itemId, quantity, container, activeChar, null);
		if (newItem == null)
		{
			activeChar.sendMessage("Failed to transfer the item to the auction house. The fee has been refunded.");
			activeChar.addAdena(ItemProcessType.AUCTION, saleFee, activeChar, true);
			return;
		}
		
		final AuctionHouse entrance = AuctionHouse.getEntranceFromItem(newItem);
		final long expirationTime = System.currentTimeMillis() + (duration * 24L * 60 * 60 * 1000);
		final AuctionHouseEntranceItem newAuction = new AuctionHouseEntranceItem(entrance.getTopId(), activeChar.getObjectId(), newItem, (int) quantity, salePrice, expirationTime);
		
		_entrancesById.get(entrance.getTopId()).addItem(newAuction);
		addNewAuctionToDB(newItem.getObjectId(), activeChar.getObjectId(), (int) quantity, salePrice, expirationTime);
		
		activeChar.sendMessage("Your item has been successfully listed for auction.");
	}
	
	public synchronized void cancelAuction(Player activeChar, StatSet set)
	{
		final int cancelObjectId = set.getInt("cancelConfirm", -1);
		if (cancelObjectId < 0)
		{
			return;
		}
		
		final AuctionHouseEntranceItem itemToCancel = getAuction(cancelObjectId);
		
		if ((itemToCancel == null) || (itemToCancel.getCharId() != activeChar.getObjectId()))
		{
			activeChar.sendMessage("The auction you are trying to cancel was not found.");
			return;
		}
		
		final AuctionHouseItem container = _containersByCharId.get(activeChar.getObjectId());
		if (container == null)
		{
			LOGGER.warning("AuctionHouseManager: Null container for player " + activeChar.getName() + " during cancel.");
			return;
		}
		
		final Item itemInContainer = container.getItemByObjectId(cancelObjectId);
		if (itemInContainer == null)
		{
			activeChar.sendMessage("The item to be cancelled was not found in the auction house container.");
			modifyAuctionItemCountToDB(itemToCancel, 0);
			return;
		}
		
		if (!activeChar.getInventory().validateCapacity(1) || !activeChar.getInventory().validateWeight(itemInContainer.getTemplate().getWeight() * itemInContainer.getCount()))
		{
			activeChar.sendPacket(SystemMessageId.YOUR_INVENTORY_IS_FULL);
			return;
		}
		
		container.transferItem(ItemProcessType.AUCTION, cancelObjectId, itemInContainer.getCount(), activeChar.getInventory(), activeChar, null);
		
		modifyAuctionItemCountToDB(itemToCancel, 0);
		activeChar.sendMessage("Your auction has been successfully cancelled.");
	}
	
	public synchronized void purchaseItem(Player activeChar, AuctionHouseEntranceItem item, int purchaseCount)
	{
		if ((item == null) || item.isRemoved())
		{
			activeChar.sendMessage("The selected auction couldn't be purchased.");
			return;
		}
		
		if (activeChar.isProcessingTransaction() || activeChar.isInStoreMode())
		{
			activeChar.sendMessage("You cannot purchase an item while in a transaction or private store.");
			return;
		}
		
		if (item.getCharId() == activeChar.getObjectId())
		{
			activeChar.sendMessage("You can't purchase your own items!");
			return;
		}
		
		final ItemContainer ownerContainer = _containersByCharId.get(item.getCharId());
		if ((ownerContainer == null) || (ownerContainer.getItemByObjectId(item.getObjectId()) == null))
		{
			activeChar.sendMessage("You can't purchase this item. The owner's items are not available.");
			return;
		}
		
		final long totalPrice = item.getPrice() * purchaseCount;
		if (activeChar.getAdena() < totalPrice)
		{
			activeChar.sendMessage("Not enough adena to purchase this item.");
			return;
		}
		
		if (!activeChar.getInventory().validateCapacity(1) || !activeChar.getInventory().validateWeight(item.getItemInstance().getTemplate().getWeight() * purchaseCount))
		{
			activeChar.sendPacket(SystemMessageId.YOUR_INVENTORY_IS_FULL);
			return;
		}
		
		if (!activeChar.reduceAdena(ItemProcessType.AUCTION, totalPrice, activeChar, true))
		{
			activeChar.sendMessage("Not enough adena to purchase this item.");
			return;
		}
		
		final Item transferredItem = ownerContainer.transferItem(ItemProcessType.AUCTION, item.getObjectId(), purchaseCount, activeChar.getInventory(), activeChar, null);
		if (transferredItem == null)
		{
			LOGGER.warning("AuctionHouseManager: Item transfer failed for item objId: " + item.getObjectId());
			activeChar.sendMessage("The transaction failed. Adena has been returned.");
			activeChar.addAdena(ItemProcessType.AUCTION, totalPrice, activeChar, true);
			return;
		}
		
		final String mailMessage = "The player " + activeChar.getName() + " has bought your item " + item.getItemInstance().getTemplate().getName() + " x" + purchaseCount + " for " + totalPrice + " Adena.";
		final Message msg = new Message(item.getCharId(), "Auction House Sale", mailMessage, MessageSenderType.AUCTION);
		final Mail attachments = msg.createAttachments();
		attachments.addItem(ItemProcessType.AUCTION, Inventory.ADENA_ID, totalPrice, null, null);
		MailManager.getInstance().sendMessage(msg);
		
		modifyAuctionItemCountToDB(item, item.getQuantity() - purchaseCount);
		
		activeChar.sendMessage("You have successfully purchased " + transferredItem.getTemplate().getName() + ".");
	}
	
	// MÉTODOS PRIVADOS AUXILIARES
	
	private void addNewAuctionToDB(int itemId, int ownerId, int count, long price, long expirationTime)
	{
		try (Connection con = DatabaseFactory.getConnection();
			PreparedStatement statement = con.prepareStatement("INSERT INTO auction_house (itemId, ownerId, count, sale_price, expiration_time) VALUES (?,?,?,?,?)"))
		{
			statement.setInt(1, itemId);
			statement.setInt(2, ownerId);
			statement.setInt(3, count);
			statement.setLong(4, price);
			statement.setLong(5, expirationTime);
			statement.execute();
		}
		catch (Exception e)
		{
			LOGGER.warning("The auction couldn't be added to the DB: " + e.getMessage());
		}
	}
	
	private void modifyAuctionItemCountToDB(AuctionHouseEntranceItem item, int newCount)
	{
		item.setQuantity(newCount);
		if (item.getQuantity() <= 0)
		{
			item.setIsRemoved(true); // Marca para remoção da lista em memória
			_entrancesById.get(item.getTopId()).getItems().remove(item);
			try (Connection con = DatabaseFactory.getConnection();
				PreparedStatement statement = con.prepareStatement("DELETE FROM auction_house WHERE itemId=?"))
			{
				statement.setInt(1, item.getObjectId());
				statement.execute();
			}
			catch (Exception e)
			{
				LOGGER.warning("The auction couldn't be deleted from the DB: " + e.getMessage());
			}
		}
		else
		{
			try (Connection con = DatabaseFactory.getConnection();
				PreparedStatement statement = con.prepareStatement("UPDATE auction_house SET count=? WHERE itemId=?"))
			{
				statement.setInt(1, item.getQuantity());
				statement.setInt(2, item.getObjectId());
				statement.executeUpdate();
			}
			catch (Exception e)
			{
				LOGGER.warning("The Auction item couldn't be updated to the DB: " + e.getMessage());
			}
		}
	}
	
	private boolean filterByRank(ItemTemplate template, String rank)
	{
		switch (rank)
		{
			case "NG":
				return template.getCrystalType() == CrystalType.NONE;
			case "D":
				return template.getCrystalType() == CrystalType.D;
			case "C":
				return template.getCrystalType() == CrystalType.C;
			case "B":
				return template.getCrystalType() == CrystalType.B;
			case "A":
				return template.getCrystalType() == CrystalType.A;
			case "S":
				return template.getCrystalType() == CrystalType.S;
			case "S80":
				return template.getCrystalType() == CrystalType.S80;
			case "S84":
				return template.getCrystalType() == CrystalType.S84;
			default: // "All"
				return true;
		}
	}
	
	private Comparator<AuctionHouseEntranceItem> getComparator(String sortOrder)
	{
		switch (sortOrder)
		{
			case "NameDesc":
				return Comparator.comparing((AuctionHouseEntranceItem i) -> i.getItemInstance().getTemplate().getName()).reversed();
			case "RankAsc":
				return Comparator.<AuctionHouseEntranceItem> comparingInt(i -> i.getItemInstance().getTemplate().getCrystalType().getLevel());
			case "RankDesc":
				return Comparator.<AuctionHouseEntranceItem> comparingInt(i -> i.getItemInstance().getTemplate().getCrystalType().getLevel()).reversed();
			case "CountAsc":
				return Comparator.comparingInt(AuctionHouseEntranceItem::getQuantity);
			case "CountDesc":
				return Comparator.comparingInt(AuctionHouseEntranceItem::getQuantity).reversed();
			case "PriceAsc":
				return Comparator.comparingLong(AuctionHouseEntranceItem::getPrice);
			case "PriceDesc":
				return Comparator.comparingLong(AuctionHouseEntranceItem::getPrice).reversed();
			case "NameAsc":
			default:
				return Comparator.comparing((AuctionHouseEntranceItem i) -> i.getItemInstance().getTemplate().getName());
		}
	}
	
	public double getTemplateStat(ItemTemplate template, Stat stat)
	{
		if ((template == null) || (template.getFuncTemplates() == null))
		{
			return 0;
		}
		for (FuncTemplate ft : template.getFuncTemplates())
		{
			if ((ft.getStat() == stat) && (ft.getOrder() == 0x10))
			{
				return ft.getValue();
			}
		}
		return 0;
	}
	
	// SINGLETON
	public static AuctionHouseManager getInstance()
	{
		return SingletonHolder.INSTANCE;
	}
	
	private static class SingletonHolder
	{
		protected static final AuctionHouseManager INSTANCE = new AuctionHouseManager();
	}
}