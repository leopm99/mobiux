package handlers.communityboard.buffer.exceptions;

public class NoPartyException extends Exception
{
	public NoPartyException()
	{
		super("You are not in a party");
	}
}