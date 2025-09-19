package handlers.communityboard.buffer.exceptions;

public class SchemeLimitException extends Exception
{
	public SchemeLimitException(int maxSchemes)
	{
		super("You have reached the maximum number of schemes (" + maxSchemes + ")!");
	}
}