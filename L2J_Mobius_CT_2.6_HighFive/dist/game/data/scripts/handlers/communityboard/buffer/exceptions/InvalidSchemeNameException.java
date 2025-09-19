package handlers.communityboard.buffer.exceptions;

public class InvalidSchemeNameException extends Exception
{
	public InvalidSchemeNameException()
	{
		super("Scheme name must contain 1-14 characters and only alphanumeric characters and . , - + ! ?");
	}
}