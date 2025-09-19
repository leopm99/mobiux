package org.l2jmobius.gameserver.features.auctionhouse.builder;

import java.text.DecimalFormat;
import java.util.List;
import java.util.logging.Logger;

import org.l2jmobius.gameserver.cache.HtmCache;
import org.l2jmobius.gameserver.data.sql.CharInfoTable;
import org.l2jmobius.gameserver.features.auctionhouse.managers.AuctionHouseManager;
import org.l2jmobius.gameserver.features.auctionhouse.model.AuctionHouseEntrance;
import org.l2jmobius.gameserver.features.auctionhouse.model.AuctionHouseEntranceItem;
import org.l2jmobius.gameserver.model.Elementals;
import org.l2jmobius.gameserver.model.StatSet;
import org.l2jmobius.gameserver.model.actor.Player;
import org.l2jmobius.gameserver.model.item.Armor;
import org.l2jmobius.gameserver.model.item.ItemTemplate;
import org.l2jmobius.gameserver.model.item.Weapon;
import org.l2jmobius.gameserver.model.item.instance.Item;
import org.l2jmobius.gameserver.model.stats.Stat;
import org.l2jmobius.gameserver.model.stats.functions.FuncTemplate;

public final class AuctionHtmlBuilder
{
	@SuppressWarnings("unused")
	private static final Logger LOGGER = Logger.getLogger(AuctionHtmlBuilder.class.getName());
	private static final DecimalFormat DECIMAL_FORMATTER = new DecimalFormat("#,##0");
	
	private AuctionHtmlBuilder()
	{
	}
	
	public static String buildMainPage(Player player, StatSet params)
	{
		String html = HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/auction/server.htm");
		if (html == null)
		{
			return "<html><body>Auction House server.htm is missing.</body></html>";
		}
		
		final List<AuctionHouseEntranceItem> items = AuctionHouseManager.getInstance().getItems(params);
		
		final int totalItems = items.size();
		final int totalPages = (int) Math.ceil((double) totalItems / 9);
		final int currentPage = Math.max(1, Math.min(params.getInt("page", 1), totalPages == 0 ? 1 : totalPages));
		final int startIndex = (currentPage - 1) * 9;
		final List<AuctionHouseEntranceItem> paginatedItems = items.subList(startIndex, Math.min(startIndex + 9, totalItems));
		
		html = html.replace("%navigation%", HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/navigation.html"));
		html = html.replace("%bbsCommand%", "_bbsauction");
		html = html.replace("%categorias%", buildCategoryMenu(params));
		html = html.replace("%item_rows%", buildItemTable(paginatedItems, params));
		html = html.replace("%pagination%", buildPagination(params, currentPage, totalPages));
		html = html.replace("%itemCount%", "(" + totalItems + ")");
		html = html.replace("%adenaCount%", DECIMAL_FORMATTER.format(player.getAdena()));
		html = html.replace("%selectedGrade%", params.getString("rank", "All"));
		
		final String baseBypass = commandForPage(params, 1).replaceAll(";page;1", "");
		html = html.replace("%applyButtonAction%", "bypass " + baseBypass.replaceAll(";rank;[^;]*", "") + ";rank;$rank");
		html = html.replace("%searchButtonAction%", "bypass " + baseBypass.replaceAll(";search;[^;]*", "") + ";search;$search");
		html = html.replace("%refreshButtonAction%", "bypass " + commandForPage(params, currentPage));
		
		final String order = params.getString("order", "NameAsc");
		html = html.replace("%itemOrderAction%", "bypass " + baseBypass.replaceAll(";order;[^;]*", "") + ";order;" + (order.equals("NameAsc") ? "NameDesc" : "NameAsc"));
		html = html.replace("%rankOrderAction%", "bypass " + baseBypass.replaceAll(";order;[^;]*", "") + ";order;" + (order.equals("RankAsc") ? "RankDesc" : "RankAsc"));
		html = html.replace("%countOrderAction%", "bypass " + baseBypass.replaceAll(";order;[^;]*", "") + ";order;" + (order.equals("CountAsc") ? "CountDesc" : "CountAsc"));
		html = html.replace("%priceOrderAction%", "bypass " + baseBypass.replaceAll(";order;[^;]*", "") + ";order;" + (order.equals("PriceAsc") ? "PriceDesc" : "PriceAsc"));
		
		final int selectedItemId = params.getInt("selectedItemId", -1);
		if (selectedItemId > 0)
		{
			html = html.replace("%purchaseButtonName%", "Purchase");
			html = html.replace("%purchaseButtonAction%", "bypass _bbsauction;purchase;selectedItemId;" + selectedItemId);
		}
		else
		{
			html = html.replace("%purchaseButtonName%", "Purchase");
			html = html.replace("%purchaseButtonAction%", "");
		}
		return html;
	}
	
	public static String buildMyAuctionsPage(Player player, StatSet params)
	{
		String html = HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/auction/player.htm");
		if (html == null)
		{
			return "<html><body>My Auctions page is missing.</body></html>";
		}
		
		if (params.getBoolean("create", false))
		{
			AuctionHouseManager.getInstance().createNewAuction(player, params);
		}
		else if (params.getInt("cancelConfirm", -1) >= 0)
		{
			AuctionHouseManager.getInstance().cancelAuction(player, params);
		}
		
		html = html.replace("%bbsCommand%", "_bbsauction");
		html = html.replace("%navigation%", HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/navigation.html"));
		html = html.replace("%inventario%", buildMyInventoryGrid(player, params));
		html = html.replace("%inventarioFlechas%", buildInventoryArrows(player, params));
		html = html.replace("%itemSelected%", buildItemSelectedInfo(player, params));
		html = html.replace("%tablas%", buildMyAuctionsTable(player, params));
		html = html.replace("%adenaCount%", DECIMAL_FORMATTER.format(player.getAdena()));
		html = html.replace("%itemCount%", "(" + AuctionHouseManager.getInstance().getPlayerAuctions(player).size() + "/10)");
		html = html.replace("%quantity%", getFormQuantity(player, params));
		html = html.replace("%salePrice%", getFormSalePrice(params));
		html = html.replace("%duration%", getFormDuration(params));
		html = html.replace("%totalPrice%", getFormTotalPrice(params));
		html = html.replace("%saleFee%", getFormSaleFee(params));
		html = html.replace("%auctionButtonName%", getFormAuctionButtonName(params));
		html = html.replace("%auctionButtonAction%", getFormAuctionButtonAction(params));
		html = html.replace("%cancelButtonName%", getFormCancelButtonName(params));
		html = html.replace("%cancelButtonAction%", getFormCancelButtonAction(params));
		
		return html;
	}
	
	public static String buildPurchasePage(Player player, StatSet params)
	{
		String html = HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/auction/purchase.htm");
		if (html == null)
		{
			return "<html><body>Purchase page is missing.</body></html>";
		}
		
		final int selectedItemId = params.getInt("selectedItemId", -1);
		final AuctionHouseEntranceItem item = AuctionHouseManager.getInstance().getAuction(selectedItemId);
		
		if (item == null)
		{
			return buildInfoPage(player, "This item is no longer available.");
		}
		
		if (params.getBoolean("confirm", false))
		{
			AuctionHouseManager.getInstance().purchaseItem(player, item, params.getInt("purchaseCount", 1));
			return buildMainPage(player, new StatSet());
		}
		
		final int purchaseCount = Math.min(item.getQuantity(), params.getInt("purchaseCount", 1));
		final long totalPrice = purchaseCount * item.getPrice();
		
		html = html.replace("%navigation%", HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/navigation.html"));
		html = html.replace("%itemSelected%", buildPurchaseItemSelected(item));
		html = html.replace("%quantity%", "<button value=\"" + DECIMAL_FORMATTER.format(purchaseCount) + "\" width=160 height=20 action=\"\" fore=L2UI_CT1.Windows_DF_TooltipBG back=L2UI_CT1.Windows_DF_TooltipBG>");
		html = html.replace("%salePrice%", DECIMAL_FORMATTER.format(item.getPrice()));
		html = html.replace("%totalPrice%", DECIMAL_FORMATTER.format(totalPrice));
		html = html.replace("%adenaCount%", DECIMAL_FORMATTER.format(player.getAdena()));
		html = html.replace("%itemName%", getCompleteItemName(item.getItemInstance(), true, true));
		html = html.replace("%itemGrade%", buildPurchaseItemGrade(item.getItemInstance()));
		html = html.replace("%sellerName%", CharInfoTable.getInstance().getNameById(item.getCharId()));
		html = html.replace("%itemStats%", buildPurchaseItemStats(item.getItemInstance()));
		html = html.replace("%itemElements%", "");
		
		final String confirmBypass = "_bbsauction;purchase;selectedItemId;" + selectedItemId + ";purchaseCount;" + purchaseCount + ";confirm;true";
		final String cancelBypass = "_bbsauction;server;select;" + selectedItemId;
		
		html = html.replace("%purchaseButtonName%", "Confirm Purchase");
		html = html.replace("%purchaseButtonAction%", "bypass " + confirmBypass);
		html = html.replace("%cancelButtonName%", "Cancel");
		html = html.replace("%cancelButtonAction%", "bypass " + cancelBypass);
		
		return html;
	}
	
	public static String buildInfoPage(Player player, String message)
	{
		String html = HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/auction/info.htm");
		if (html == null)
		{
			return "<html><body>" + message + "</body></html>";
		}
		html = html.replace("%message%", message);
		html = html.replace("%navigation%", HtmCache.getInstance().getHtm(player, "data/html/CommunityBoard/Custom/navigation.html"));
		return html;
	}
	
	private static String buildCategoryMenu(StatSet params)
	{
		final int topId = params.getInt("topId", -1);
		final String category = params.getString("category", null);
		final StringBuilder sb = new StringBuilder();
		
		AuctionHouseManager.getInstance().getCategories().entrySet().forEach(entry ->
		{
			final String categoryName = entry.getKey();
			final boolean isCategorySelected = categoryName.equals(category) || ((topId > -1) && (AuctionHouseManager.getInstance().getEntrance(topId) != null) && AuctionHouseManager.getInstance().getEntrance(topId).getCategory().equals(categoryName));
			
			sb.append("<tr>");
			if (isCategorySelected)
			{
				sb.append("<td fixwidth=10 fixheight=10 valign=top><button value=\"\" width=16 height=16 action=\"bypass _bbsauction;server;-1\" fore=L2UI_CH3.QuestWndMinusBtn back=L2UI_CH3.QuestWndMinusBtn></td>");
				sb.append("<td width=140 valign=top><font color=LEVEL>" + categoryName + "</font></td>");
				sb.append("</tr>");
				
				entry.getValue().forEach(id ->
				{
					final AuctionHouseEntrance entrance = AuctionHouseManager.getInstance().getEntrance(id);
					sb.append("<tr><td></td><td>");
					sb.append("<table width=140 cellspacing=0 bgcolor=" + (topId == id ? "726c42" : "171612") + ">");
					sb.append("<tr><td fixheight=13><button value=\"" + entrance.getTopName() + "\" width=140 height=13 action=\"bypass _bbsauction;server;" + id + "\" fore=\"\" back=\"\"></td></tr>");
					sb.append("</table></td></tr>");
				});
			}
			else
			{
				sb.append("<td fixwidth=10 fixheight=10 valign=top><button value=\"\" width=16 height=16 action=\"bypass _bbsauction;server;-1;category;" + categoryName + "\" fore=L2UI_CH3.QuestWndPlusBtn back=L2UI_CH3.QuestWndPlusBtn></td>");
				sb.append("<td width=140 valign=top><button value=\"" + categoryName + "\" width=120 height=16 action=\"bypass _bbsauction;server;-1;category;" + categoryName + "\" back=\"L2UI_ct1.button_df\" fore=\"L2UI_ct1.button_df\"></td>");
				sb.append("</tr>");
			}
		});
		return sb.toString();
	}
	
	private static String buildItemTable(List<AuctionHouseEntranceItem> items, StatSet params)
	{
		final StringBuilder sb = new StringBuilder();
		if (items.isEmpty())
		{
			sb.append("<tr><td colspan=5 align=center>No items found.</td></tr>");
		}
		else
		{
			boolean changeColor = false;
			for (AuctionHouseEntranceItem item : items)
			{
				final ItemTemplate template = item.getItemInstance().getTemplate();
				final String bypass = "bypass " + commandToSelect(params, item.getObjectId());
				String rowBg = (item.getObjectId() == params.getInt("selectedItemId", -1)) ? " bgcolor=999a45" : " bgcolor=" + (changeColor ? "23221e" : "171612");
				
				sb.append("<tr height=36" + rowBg + ">");
				sb.append("<td width=40 align=center>");
				sb.append("<table width=32 height=32 background=\"" + template.getIcon() + "\"><tr><td>");
				sb.append("<button value=\" \" action=\"" + bypass + "\" width=32 height=32 back=\"\" fore=\"\">");
				sb.append("</td></tr></table>");
				sb.append("</td>");
				sb.append("<td width=250>" + template.getName() + (item.getItemInstance().getEnchantLevel() > 0 ? " +" + item.getItemInstance().getEnchantLevel() : "") + "</td>");
				sb.append("<td width=60 align=center>" + template.getCrystalType().name() + "</td>");
				sb.append("<td width=70 align=center>" + DECIMAL_FORMATTER.format(item.getQuantity()) + "</td>");
				sb.append("<td width=130 align=center><font color=777978>" + DECIMAL_FORMATTER.format(item.getPrice()) + "</font></td>");
				sb.append("</tr>");
				changeColor = !changeColor;
			}
		}
		return sb.toString();
	}
	
	private static String buildPagination(StatSet params, int currentPage, int totalPages)
	{
		if (totalPages <= 1)
		{
			return "";
		}
		final StringBuilder sb = new StringBuilder();
		sb.append("<table width=200><tr>");
		if (currentPage > 1)
		{
			sb.append("<td align=right><button value=\"<\" action=\"bypass " + commandForPage(params, currentPage - 1) + "\" width=20 height=20 back=L2UI_CT1.Button_DF_Down fore=L2UI_CT1.Button_DF></td>");
		}
		else
		{
			sb.append("<td width=20></td>");
		}
		sb.append("<td align=center width=160> Page " + currentPage + " / " + totalPages + " </td>");
		if (currentPage < totalPages)
		{
			sb.append("<td align=left><button value=\">\" action=\"bypass " + commandForPage(params, currentPage + 1) + "\" width=20 height=20 back=L2UI_CT1.Button_DF_Down fore=L2UI_CT1.Button_DF></td>");
		}
		else
		{
			sb.append("<td width=20></td>");
		}
		sb.append("</tr></table>");
		return sb.toString();
	}
	
	private static String buildMyInventoryGrid(Player player, StatSet params)
	{
		final List<Item> sellList = AuctionHouseManager.getInstance().getPlayerSellableItems(player);
		if (sellList.isEmpty())
		{
			return "<tr><td></td></tr>";
		}
		final int selectedItemId = params.getInt("itemId", 0);
		final int currentPage = params.getInt("page", 0);
		final StringBuilder sb = new StringBuilder();
		final int itemsPerLine = 4;
		final int start = currentPage * itemsPerLine;
		final int end = Math.min(start + (itemsPerLine * 3), sellList.size());
		for (int i = start; i < end; i++)
		{
			if ((i % itemsPerLine) == 0)
			{
				sb.append("<tr>");
			}
			final Item item = sellList.get(i);
			final String bypass = "bypass _bbsauction;my;itemId;" + item.getObjectId() + ";page;" + currentPage;
			sb.append("<td fixwidth=42 height=42 valign=top>");
			if (item.getObjectId() == selectedItemId)
			{
				sb.append("<table width=42 height=42 cellpadding=5 cellspacing=0 background=BranchSys.br_icon_limited><tr><td align=center valign=middle>");
				sb.append("<table width=32 height=32 background=\"" + item.getTemplate().getIcon() + "\"><tr><td>");
				sb.append("<button value=\" \" action=\"\" width=32 height=32 back=\"\" fore=\"\">");
				sb.append("</td></tr></table></td></tr></table>");
			}
			else
			{
				sb.append("<table width=42 height=42 cellpadding=5 cellspacing=0><tr><td align=center valign=middle>");
				sb.append("<table width=32 height=32 background=\"" + item.getTemplate().getIcon() + "\"><tr><td>");
				sb.append("<button value=\" \" action=\"" + bypass + "\" width=32 height=32 back=\"\" fore=\"\">");
				sb.append("</td></tr></table></td></tr></table>");
			}
			sb.append("</td>");
			if ((((i + 1) % itemsPerLine) == 0) || ((i + 1) == end))
			{
				for (int j = 0; j < (itemsPerLine - (i % itemsPerLine) - 1); j++)
				{
					sb.append("<td></td>");
				}
				sb.append("</tr>");
			}
		}
		return sb.toString();
	}
	
	private static String buildMyAuctionsTable(Player player, StatSet params)
	{
		final List<AuctionHouseEntranceItem> myItems = AuctionHouseManager.getInstance().getPlayerAuctions(player);
		final StringBuilder sb = new StringBuilder();
		boolean changeColor = false;
		final int selectedAuctionId = params.getInt("selectedAuction", -1);
		for (int i = 0; i < 10; i++)
		{
			sb.append("<table width=340 height=36 cellspacing=-1 bgcolor=" + (changeColor ? "171612" : "23221e") + ">");
			if (i < myItems.size())
			{
				final AuctionHouseEntranceItem item = myItems.get(i);
				sb.append((item.getObjectId() == selectedAuctionId) ? "<tr bgcolor=999a45>" : "<tr>");
				sb.append("<td width=38 align=center valign=middle>");
				sb.append("<table width=32 height=32 background=\"" + item.getItemInstance().getTemplate().getIcon() + "\"><tr><td>");
				sb.append("<button value=\" \" action=\"bypass _bbsauction;my;selectedAuction;" + item.getObjectId() + "\" width=32 height=32 back=\"\" fore=\"\">");
				sb.append("</td></tr></table></td>");
				sb.append("<td width=122>" + getCompleteItemName(item.getItemInstance(), false, true) + "</td>");
				sb.append("<td width=80 align=center>" + DECIMAL_FORMATTER.format(item.getPrice()) + "</td>");
				sb.append("<td width=50 align=center>" + item.getRemainingTimeString() + "</td>");
				sb.append("</tr>");
			}
			else
			{
				sb.append("<tr><td width=340></td></tr>");
			}
			sb.append("</table>");
			changeColor = !changeColor;
		}
		return sb.toString();
	}
	
	private static String commandForPage(StatSet params, int page)
	{
		final int topId = params.getInt("topId", -1);
		final String category = params.getString("category", null);
		final String rank = params.getString("rank", "All");
		final String order = params.getString("order", "NameAsc");
		final String search = params.getString("search", "");
		return String.format("_bbsauction;server;topId;%d;page;%d%s;rank;%s;order;%s%s", topId, page, (category != null ? ";category;" + category : ""), rank, order, (!search.isEmpty() ? ";search;" + search : ""));
	}
	
	private static String commandToSelect(StatSet params, int selectedItemId)
	{
		return commandForPage(params, params.getInt("page", 1)) + ";select;" + selectedItemId;
	}
	
	private static String getFormQuantity(Player player, StatSet params)
	{
		final int itemId = params.getInt("itemId", 0);
		if (params.getBoolean("apply", false))
		{
			return "<button value=\"" + params.getLong("quantity", 1) + "\" width=120 height=20 action=\"\" fore=L2UI_CT1.Windows_DF_TooltipBG back=L2UI_CT1.Windows_DF_TooltipBG>";
		}
		final Item item = (itemId > 0) ? player.getInventory().getItemByObjectId(itemId) : null;
		if ((item == null) || !item.isStackable())
		{
			return "<button value=\"1\" width=120 height=20 action=\"\" fore=L2UI_CT1.Windows_DF_TooltipBG back=L2UI_CT1.Windows_DF_TooltipBG>";
		}
		return "<edit var=\"quantity\" width=120 height=10 value=\"" + item.getCount() + "\">";
	}
	
	private static String getFormSalePrice(StatSet params)
	{
		if (params.getBoolean("apply", false))
		{
			return "<button value=\"" + DECIMAL_FORMATTER.format(params.getLong("saleprice", 0)) + "\" width=120 height=20 action=\"\" fore=L2UI_CT1.Windows_DF_TooltipBG back=L2UI_CT1.Windows_DF_TooltipBG>";
		}
		return "<edit var=\"saleprice\" width=120 height=10>";
	}
	
	private static String getFormDuration(StatSet params)
	{
		if (params.getBoolean("apply", false))
		{
			return "<button value=\"" + params.getInt("duration", 1) + " day(s)\" width=120 height=20 action=\"\" fore=L2UI_CT1.Windows_DF_TooltipBG back=L2UI_CT1.Windows_DF_TooltipBG>";
		}
		return "<combobox var=\"duration\" width=120 height=10 list=\"1;2;3;4;5;6;7;8;9\">";
	}
	
	private static String getFormTotalPrice(StatSet params)
	{
		if (!params.getBoolean("apply", false))
		{
			return "0";
		}
		return DECIMAL_FORMATTER.format(params.getLong("quantity", 1) * params.getLong("saleprice", 0));
	}
	
	private static String getFormSaleFee(StatSet params)
	{
		if (!params.getBoolean("apply", false))
		{
			return "0";
		}
		final long saleFee = (long) Math.max(1000, params.getLong("quantity", 1) * params.getLong("saleprice", 0) * params.getInt("duration", 1) * 0.01);
		return DECIMAL_FORMATTER.format(saleFee);
	}
	
	private static String getFormAuctionButtonName(StatSet params)
	{
		if (params.getInt("itemId", 0) <= 0)
		{
			return "Auction Item";
		}
		if (params.getBoolean("apply", false))
		{
			return "Confirm Auction";
		}
		return "Apply";
	}
	
	private static String getFormAuctionButtonAction(StatSet params)
	{
		final int itemId = params.getInt("itemId", 0);
		if (itemId == 0)
		{
			return "";
		}
		if (params.getBoolean("apply", false))
		{
			return String.format("bypass _bbsauction;my;create;true;itemId;%d;quantity;%d;saleprice;%d;duration;%d", itemId, params.getLong("quantity"), params.getLong("saleprice"), params.getInt("duration"));
		}
		return "bypass _bbsauction;my;apply;true;itemId;" + itemId + ";quantity;$quantity;saleprice;$saleprice;duration;$duration";
	}
	
	private static String getFormCancelButtonName(StatSet params)
	{
		if ((params.getInt("selectedAuction", -1) >= 0) && (params.getInt("cancel", -1) >= 0))
		{
			return "Confirm Cancel";
		}
		return "Cancel Auction";
	}
	
	private static String getFormCancelButtonAction(StatSet params)
	{
		final int selectedAuctionId = params.getInt("selectedAuction", -1);
		if (selectedAuctionId < 0)
		{
			return "";
		}
		if (params.getInt("cancel", -1) == selectedAuctionId)
		{
			return "bypass _bbsauction;my;cancelConfirm;" + selectedAuctionId;
		}
		return "bypass _bbsauction;my;selectedAuction;" + selectedAuctionId + ";cancel;" + selectedAuctionId;
	}
	
	private static String getCompleteItemName(Item item, boolean showCompleteInfo, boolean showIcons)
	{
		if (item == null)
		{
			return "";
		}
		
		final StringBuilder builder = new StringBuilder();
		
		if (item.getEnchantLevel() > 0)
		{
			builder.append("<font color=a09675>+" + item.getEnchantLevel() + "</font> ");
		}
		
		final String[] parts = item.getTemplate().getName().split(" - ");
		if (parts.length > 2)
		{
			builder.append("<font color=fcf900>" + parts[0] + " - " + parts[1] + "</font> <font color=d3aa4e>" + parts[2] + "</font> ");
		}
		else if (parts.length > 1)
		{
			builder.append(parts[0] + " <font color=d3aa4e>" + parts[1] + "</font> ");
		}
		else
		{
			builder.append(parts[0] + " ");
		}
		
		if (showCompleteInfo)
		{
			if (item.getAttackElementPower() > 0)
			{
				builder.append("<font color=");
				switch (item.getAttackElementType())
				{
					case Elementals.WATER:
						builder.append("396191>Water +");
						break;
					case Elementals.DARK:
						builder.append("52544b>Dark +");
						break;
					case Elementals.EARTH:
						builder.append("68692f>Earth +");
						break;
					case Elementals.FIRE:
						builder.append("914e39>Fire +");
						break;
					case Elementals.HOLY:
						builder.append("7a878b>Holy +");
						break;
					case Elementals.WIND:
						builder.append("324461>Wind +");
						break;
				}
				builder.append(item.getAttackElementPower() + "</font>");
			}
			for (byte i = 0; i < 6; i++)
			{
				if (item.getElementDefAttr(i) > 0)
				{
					builder.append(" <font color=");
					switch (i)
					{
						case Elementals.WATER:
							builder.append("396191>Water +");
							break;
						case Elementals.DARK:
							builder.append("52544b>Dark +");
							break;
						case Elementals.EARTH:
							builder.append("68692f>Earth +");
							break;
						case Elementals.FIRE:
							builder.append("914e39>Fire +");
							break;
						case Elementals.HOLY:
							builder.append("7a878b>Holy +");
							break;
						case Elementals.WIND:
							builder.append("324461>Wind +");
							break;
					}
					builder.append(item.getElementDefAttr(i) + "</font>");
				}
			}
		}
		
		// O argumento showIcons é tratado pela lógica de formatação de nome, que é a mesma.
		// A versão sem showCompleteInfo e showIcons retorna apenas o nome simples com encantamento.
		if (!showCompleteInfo && !showIcons)
		{
			return (item.getEnchantLevel() > 0 ? "+" + item.getEnchantLevel() + " " : "") + item.getTemplate().getName();
		}
		
		return builder.toString();
	}
	
	private static String buildPurchaseItemSelected(AuctionHouseEntranceItem item)
	{
		return "<tr><td width=35 valign=middle><img src=" + item.getItemInstance().getTemplate().getIcon() + " width=32 height=32></td><td width=5></td><td fixwidth=225 align=center>" + getCompleteItemName(item.getItemInstance(), true, false) + (item.getQuantity() > 1 ? " X" + item.getQuantity() : "") + "</td></tr>";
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
	
	private static String buildPurchaseItemGrade(Item item)
	{
		final StringBuilder sb = new StringBuilder();
		sb.append("<tr>");
		switch (item.getTemplate().getCrystalType())
		{
			case D:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_D width=16 height=16></td>");
				break;
			case C:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_C width=16 height=16></td>");
				break;
			case B:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_B width=16 height=16></td>");
				break;
			case A:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_A width=16 height=16></td>");
				break;
			case S:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_S width=16 height=16></td>");
				break;
			case S80:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_S width=16 height=16></td><td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_80 width=16 height=16></td>");
				break;
			case S84:
				sb.append("<td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_S width=16 height=16></td><td fixwidth=16 fixheight=16><img src=L2UI_CT1.Icon_DF_ItemGrade_84 width=16 height=16></td>");
				break;
			default:
				sb.append("<td></td>");
				break;
		}
		sb.append("</tr>");
		return sb.toString();
	}
	
	private static String buildPurchaseItemStats(Item item)
	{
		final ItemTemplate template = item.getTemplate();
		
		if (template instanceof Weapon)
		{
			final long pAtk = (long) AuctionHouseManager.getInstance().getTemplateStat(template, Stat.POWER_ATTACK);
			final long mAtk = (long) AuctionHouseManager.getInstance().getTemplateStat(template, Stat.MAGIC_ATTACK);
			return "<tr><td height=25 align=center><font color=888a89>P. Atk:</font> <font color=a09675>" + pAtk + "</font></td></tr>" + "<tr><td height=25 align=center><font color=888a89>M. Atk:</font> <font color=a09675>" + mAtk + "</font></td></tr>";
		}
		
		if (template instanceof Armor)
		{
			final long pDef = (long) AuctionHouseManager.getInstance().getTemplateStat(template, Stat.POWER_DEFENCE);
			final long mDef = (long) AuctionHouseManager.getInstance().getTemplateStat(template, Stat.MAGIC_DEFENCE);
			return "<tr><td height=25 align=center><font color=888a89>P. Def:</font> <font color=a09675>" + pDef + "</font></td></tr>" + "<tr><td height=25 align=center><font color=888a89>M. Def:</font> <font color=a09675>" + mDef + "</font></td></tr>";
		}
		
		return "";
	}
	
	private static String buildItemSelectedInfo(Player player, StatSet params)
	{
		final int selectedItemId = params.getInt("itemId", 0);
		if (selectedItemId == 0)
		{
			return "<tr><td align=center>Select an item from your inventory.</td></tr>";
		}
		
		final Item item = player.getInventory().getItemByObjectId(selectedItemId);
		if (item == null)
		{
			return "<tr><td align=center>Item not found.</td></tr>";
		}
		
		final StringBuilder sb = new StringBuilder();
		sb.append("<tr>");
		sb.append("<td width=40><table width=32 height=32 background=\"" + item.getTemplate().getIcon() + "\"><tr><td></td></tr></table></td>");
		sb.append("<td width=168>" + getCompleteItemName(item, true, false) + (item.getCount() > 1 ? " x" + DECIMAL_FORMATTER.format(item.getCount()) : "") + "</td>");
		sb.append("</tr>");
		return sb.toString();
	}
	
	private static String buildInventoryArrows(Player player, StatSet params)
	{
		final List<Item> sellList = AuctionHouseManager.getInstance().getPlayerSellableItems(player);
		if (sellList.size() <= 12) // 3 linhas de 4 itens
		{
			return "";
		}
		
		final int currentPage = params.getInt("page", 0);
		// A paginação do inventário é por "bloco" de 3 linhas.
		final int maxPage = (int) Math.ceil((double) sellList.size() / 4) - 3;
		
		final StringBuilder sb = new StringBuilder();
		sb.append("<table cellpadding=-2 cellspacing=3><tr>");
		sb.append("<td></td>");
		
		if (currentPage > 0)
		{
			sb.append("<td fixheight=16><button value=\"\" width=16 height=16 action=\"bypass _bbsauction;my;page;0\" fore=L2UI_CH3.shortcut_prev_down back=L2UI_CH3.shortcut_prev></td>");
		}
		
		sb.append("<td height=115></td>");
		
		if (currentPage < maxPage)
		{
			sb.append("<td fixheight=16><button value=\"\" width=16 height=16 action=\"bypass _bbsauction;my;page;" + (currentPage + 1) + "\" fore=L2UI_CH3.shortcut_next_down back=L2UI_CH3.shortcut_next></td>");
		}
		
		sb.append("</tr></table>");
		return sb.toString();
	}
	
}