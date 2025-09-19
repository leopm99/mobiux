package handlers.communityboard.buffer.exceptions;

public class InsufficientCurrencyException extends Exception
{
	private final int requiredAmount;
	
	public InsufficientCurrencyException(int requiredAmount)
	{
		super("Insufficient currency");
		this.requiredAmount = requiredAmount;
	}
	
	public int getRequiredAmount()
	{
		return requiredAmount;
	}
}