package handlers.communityboard.buffer;

import java.util.StringTokenizer;

import handlers.communityboard.buffer.exceptions.InvalidCommandException;

public class CommandParser
{
	
	public static String getToken(String command, int position)
	{
		StringTokenizer st = new StringTokenizer(command, ";");
		for (int i = 0; i < position; i++)
		{
			if (!st.hasMoreTokens())
			{
				return "";
			}
			st.nextToken();
		}
		return st.hasMoreTokens() ? st.nextToken() : "";
	}
	
	public static int getIntToken(String command, int position, int defaultValue)
	{
		try
		{
			String token = getToken(command, position);
			return token.isEmpty() ? defaultValue : Integer.parseInt(token);
		}
		catch (NumberFormatException e)
		{
			return defaultValue;
		}
	}
	
	public static ApplyBuffParams parseApplyBuffCommand(String command) throws InvalidCommandException
	{
		StringTokenizer st = new StringTokenizer(command, ";");
		if (st.countTokens() < 6)
		{
			throw new InvalidCommandException("Invalid apply buff command format");
		}
		
		st.nextToken(); // _bbsbuffcustom
		st.nextToken(); // applybuff
		
		try
		{
			return new ApplyBuffParams(Integer.parseInt(st.nextToken()), Integer.parseInt(st.nextToken()), Integer.parseInt(st.nextToken()), Integer.parseInt(st.nextToken()));
		}
		catch (NumberFormatException e)
		{
			throw new InvalidCommandException("Invalid numeric parameters");
		}
	}
	
	public static EditSchemeParams parseEditSchemeCommand(String command) throws InvalidCommandException
	{
		StringTokenizer st = new StringTokenizer(command, ";");
		if (st.countTokens() < 4)
		{
			throw new InvalidCommandException("Invalid edit scheme command format");
		}
		
		st.nextToken(); // _bbsbuffcustom
		st.nextToken(); // addtoscheme/removefromscheme
		
		return new EditSchemeParams(st.nextToken(), Integer.parseInt(st.nextToken()), st.hasMoreTokens() ? st.nextToken() : "Buffs", st.hasMoreTokens() ? Integer.parseInt(st.nextToken()) : 1);
	}
	
	public static class ApplyBuffParams
	{
		public final int skillId;
		public final int skillLevel;
		public final int currencyId;
		public final int price;
		
		public ApplyBuffParams(int skillId, int skillLevel, int currencyId, int price)
		{
			this.skillId = skillId;
			this.skillLevel = skillLevel;
			this.currencyId = currencyId;
			this.price = price;
		}
	}
	
	public static class EditSchemeParams
	{
		public final String schemeName;
		public final int skillId;
		public final String groupType;
		public final int page;
		
		public EditSchemeParams(String schemeName, int skillId, String groupType, int page)
		{
			this.schemeName = schemeName;
			this.skillId = skillId;
			this.groupType = groupType;
			this.page = page;
		}
	}
}