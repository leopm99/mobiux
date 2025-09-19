package handlers.communityboard.buffer.exceptions;

public class DuplicateSchemeException extends Exception
{
	public DuplicateSchemeException(String schemeName)
	{
		super("A scheme with the name '" + schemeName + "' already exists!");
	}
}