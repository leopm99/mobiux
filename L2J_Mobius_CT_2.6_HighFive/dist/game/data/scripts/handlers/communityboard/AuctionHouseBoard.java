package handlers.communityboard;

import org.l2jmobius.gameserver.features.auctionhouse.builder.AuctionHtmlBuilder;
import org.l2jmobius.gameserver.features.auctionhouse.parser.AuctionBypassParser;
import org.l2jmobius.gameserver.handler.CommunityBoardHandler;
import org.l2jmobius.gameserver.handler.IParseBoardHandler;
import org.l2jmobius.gameserver.model.StatSet;
import org.l2jmobius.gameserver.model.actor.Player;

public class AuctionHouseBoard implements IParseBoardHandler
{
	private static final String[] COMMANDS =
	{
		"_bbsauction"
	};
	
	@Override
	public String[] getCommandList()
	{
		return COMMANDS;
	}
	
	@Override
	public boolean onCommand(String command, Player player)
	{
		String html = null;
		try
		{
			final StatSet params = AuctionBypassParser.parse(command);
			if (command.startsWith("_bbsauction;my"))
			{
				html = AuctionHtmlBuilder.buildMyAuctionsPage(player, params);
			}
			else if (command.startsWith("_bbsauction;purchase"))
			{
				html = AuctionHtmlBuilder.buildPurchasePage(player, params);
			}
			else
			{
				html = AuctionHtmlBuilder.buildMainPage(player, params);
			}
		}
		catch (Exception e)
		{
			html = AuctionHtmlBuilder.buildInfoPage(player, "An unexpected error has occurred.");
			e.printStackTrace();
		}
		
		if (html != null)
		{
			CommunityBoardHandler.separateAndSend(html, player);
		}
		return true;
	}
}