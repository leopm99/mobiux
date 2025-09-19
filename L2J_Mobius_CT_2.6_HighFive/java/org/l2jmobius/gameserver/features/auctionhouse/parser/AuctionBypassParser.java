package org.l2jmobius.gameserver.features.auctionhouse.parser;

import java.util.StringTokenizer;

import org.l2jmobius.gameserver.model.StatSet;

/**
 * A utility class responsible for parsing community board bypass commands for the Auction House. Its sole responsibility is to convert a command string into a StatSet of parameters.
 * @author GodFather (original logic), Gemini (refactored)
 */
public final class AuctionBypassParser
{
	private static final String BBS_COMMAND = "_bbsauction";
	
	/**
	 * Private constructor to prevent instantiation.
	 */
	private AuctionBypassParser()
	{
	}
	
	/**
	 * Parses the given command string and returns a StatSet with the extracted parameters.
	 * @param command the command string to parse.
	 * @return a StatSet containing the parsed parameters, or null if the command is not valid.
	 */
	public static StatSet parse(String command)
	{
		if (command.startsWith(BBS_COMMAND + ";server"))
		{
			return parseServerCommand(command);
		}
		if (command.startsWith(BBS_COMMAND + ";my"))
		{
			return parseMyItemsCommand(command);
		}
		if (command.startsWith(BBS_COMMAND + ";purchase"))
		{
			return parsePurchaseCommand(command);
		}
		return null;
	}
	
	private static StatSet parseServerCommand(String command)
	{
		final StringTokenizer st = new StringTokenizer(command, ";");
		final StatSet set = new StatSet();
		while (st.hasMoreTokens())
		{
			final String token = st.nextToken();
			if (token.startsWith("page"))
			{
				set.set("page", token.substring(4));
			}
			else if (token.startsWith("rank"))
			{
				set.set("rank", token.substring(5).trim());
			}
			else if (token.startsWith("category"))
			{
				set.set("category", token.substring(8).trim());
			}
			else if (token.startsWith("search "))
			{
				set.set("search", token.substring(7).trim().toLowerCase());
			}
			else if (token.startsWith("selectedItemId"))
			{
				set.set("selectedItemId", token.substring(14));
			}
			else if (token.startsWith("order"))
			{
				set.set("order", token.substring(5));
			}
		}
		return set;
	}
	
	private static StatSet parseMyItemsCommand(String command)
	{
		final StringTokenizer st = new StringTokenizer(command, ";");
		final StatSet set = new StatSet();
		while (st.hasMoreTokens())
		{
			final String token = st.nextToken();
			if (token.startsWith("itemId"))
			{
				set.set("itemId", token.substring(6));
			}
			else if (token.startsWith("page"))
			{
				set.set("page", token.substring(4));
			}
			else if (token.startsWith("selectedAuction"))
			{
				set.set("selectedAuction", token.substring(15));
			}
			else if (token.startsWith("apply"))
			{
				set.set("apply", true);
			}
			else if (token.startsWith("create"))
			{
				set.set("create", true);
			}
			else if (token.startsWith("cancelConfirm"))
			{
				set.set("cancelConfirm", token.substring(13));
			}
			else if (token.startsWith("cancel"))
			{
				set.set("cancel", token.substring(6));
			}
			else if (token.startsWith("quantity"))
			{
				set.set("quantity", parseLong(token.substring(9).trim()));
			}
			else if (token.startsWith("saleprice"))
			{
				set.set("saleprice", parseLong(token.substring(10).trim()));
			}
			else if (token.startsWith("duration"))
			{
				set.set("duration", Integer.parseInt(token.substring(9, 10).trim()));
			}
		}
		return set;
	}
	
	private static StatSet parsePurchaseCommand(String command)
	{
		final StringTokenizer st = new StringTokenizer(command, ";");
		final StatSet set = new StatSet();
		while (st.hasMoreTokens())
		{
			final String token = st.nextToken();
			if (token.startsWith("page"))
			{
				set.set("page", token.substring(4));
			}
			else if (token.startsWith("rank"))
			{
				set.set("rank", token.substring(5).trim());
			}
			else if (token.startsWith("category"))
			{
				set.set("category", token.substring(8).trim());
			}
			else if (token.startsWith("search "))
			{
				set.set("search", token.substring(7).trim().toLowerCase());
			}
			else if (token.startsWith("selectedItemId"))
			{
				set.set("selectedItemId", token.substring(14));
			}
			else if (token.startsWith("order"))
			{
				set.set("order", token.substring(5));
			}
			else if (token.startsWith("apply"))
			{
				set.set("apply", true);
			}
			else if (token.startsWith("confirm"))
			{
				set.set("confirm", true);
			}
			else if (token.startsWith("purchaseCount"))
			{
				set.set("purchaseCount", Integer.parseInt(token.substring(14).trim()));
			}
		}
		return set;
	}
	
	private static long parseLong(String s)
	{
		s = s.replaceAll("[^0-9]", "");
		return s.isEmpty() ? 1 : Long.parseLong(s);
	}
}