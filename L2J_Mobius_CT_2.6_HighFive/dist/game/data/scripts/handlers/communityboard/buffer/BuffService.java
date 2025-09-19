package handlers.communityboard.buffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.l2jmobius.Config;
import org.l2jmobius.gameserver.data.SchemeBufferTable;
import org.l2jmobius.gameserver.data.xml.SkillData;
import org.l2jmobius.gameserver.model.actor.Player;
import org.l2jmobius.gameserver.model.actor.Summon;
import org.l2jmobius.gameserver.model.actor.holders.npc.BuffSkillHolder;
import org.l2jmobius.gameserver.model.item.enums.ItemProcessType;
import org.l2jmobius.gameserver.model.skill.Skill;

import handlers.communityboard.buffer.exceptions.DuplicateSchemeException;
import handlers.communityboard.buffer.exceptions.InsufficientCurrencyException;
import handlers.communityboard.buffer.exceptions.InvalidSchemeNameException;
import handlers.communityboard.buffer.exceptions.NoPartyException;
import handlers.communityboard.buffer.exceptions.SchemeLimitException;

public class BuffService
{
	private final SchemeBufferTable bufferTable = SchemeBufferTable.getInstance();
	private final SkillData skillData = SkillData.getInstance();
	
	// DENTRO DA CLASSE BuffService.java
	
	public void applySingleBuff(Player player, CommandParser.ApplyBuffParams params) throws InsufficientCurrencyException
	{
		if (player.getInventory().getInventoryItemCount(params.currencyId, -1) < params.price)
		{
			throw new InsufficientCurrencyException(params.price);
		}
		
		player.destroyItemByItemId(ItemProcessType.FEE, params.currencyId, params.price, player, true);
		
		int skillId = params.skillId;
		int skillLevel = params.skillLevel;
		
		if (player.hasPremiumStatus())
		{
			final BuffSkillHolder buffInfo = bufferTable.getAvailableBuff(skillId);
			if ((buffInfo != null) && (buffInfo.getPremiumLevel() > 0))
			{
				skillLevel = buffInfo.getPremiumLevel();
			}
		}
		
		Skill skill = skillData.getSkill(skillId, skillLevel);
		if (skill != null)
		{
			skill.applyEffects(player, player);
			if (player.hasSummon() && isPetBuff(skillId)) // isPetBuff precisa ser implementado se desejar
			{
				skill.applyEffects(player, player.getSummon());
			}
			player.sendMessage("Buff " + skill.getName() + " applied!");
		}
	}
	
	private boolean applySchemeToPlayer(List<Integer> schemeSkills, Player caster, Player target)
	{
		try
		{
			for (int skillId : schemeSkills)
			{
				BuffSkillHolder buff = bufferTable.getAvailableBuff(skillId);
				if (buff != null)
				{
					int skillLevel = buff.getLevel();
					
					if (target.hasPremiumStatus())
					{
						if (buff.getPremiumLevel() > 0)
						{
							skillLevel = buff.getPremiumLevel();
						}
					}
					
					Skill skill = skillData.getSkill(skillId, skillLevel);
					if (skill != null)
					{
						skill.applyEffects(caster, target);
					}
				}
			}
			return true;
		}
		catch (Exception e)
		{
			System.out.println("Error applying scheme to player " + target.getName() + ": " + e.getMessage());
			return false;
		}
	}
	
	public void applyScheme(Player player, String schemeName) throws InsufficientCurrencyException
	{
		List<Integer> skills = bufferTable.getScheme(player.getObjectId(), schemeName);
		int totalCost = calculateSchemeCost(skills);
		
		if (player.getInventory().getInventoryItemCount(Config.BUFFER_ITEM_ID, -1) < totalCost)
		{
			throw new InsufficientCurrencyException(totalCost);
		}
		
		player.destroyItemByItemId(ItemProcessType.FEE, Config.BUFFER_ITEM_ID, totalCost, player, true);
		
		for (int skillId : skills)
		{
			BuffSkillHolder buff = bufferTable.getAvailableBuff(skillId);
			if (buff != null)
			{
				int skillLevel = buff.getLevel();
				
				if (player.hasPremiumStatus())
				{
					if (buff.getPremiumLevel() > 0)
					{
						skillLevel = buff.getPremiumLevel();
					}
				}
				
				Skill skill = skillData.getSkill(buff.getId(), skillLevel);
				if (skill != null)
				{
					skill.applyEffects(player, player);
				}
			}
		}
	}
	
	public void createScheme(Player player, String schemeName) throws InvalidSchemeNameException, SchemeLimitException, DuplicateSchemeException
	{
		
		if (!isValidSchemeName(schemeName))
		{
			throw new InvalidSchemeNameException();
		}
		
		Map<String, List<Integer>> schemes = bufferTable.getPlayerSchemes(player.getObjectId());
		if ((schemes != null) && schemes.containsKey(schemeName))
		{
			throw new DuplicateSchemeException(schemeName);
		}
		
		if ((schemes != null) && (schemes.size() >= Config.BUFFER_MAX_SCHEMES))
		{
			throw new SchemeLimitException(Config.BUFFER_MAX_SCHEMES);
		}
		
		bufferTable.setScheme(player.getObjectId(), schemeName, new ArrayList<>());
	}
	
	public void addToScheme(Player player, CommandParser.EditSchemeParams params)
	{
		List<Integer> schemeSkills = bufferTable.getScheme(player.getObjectId(), params.schemeName);
		if (schemeSkills == null)
		{
			return;
		}
		
		Skill skill = skillData.getSkill(params.skillId, 1);
		if (skill == null)
		{
			return;
		}
		
		if (schemeSkills.contains(params.skillId))
		{
			player.sendMessage("This skill is already in the scheme.");
			return;
		}
		
		if (skill.isDance())
		{
			if (getDanceCount(schemeSkills) >= Config.DANCES_MAX_AMOUNT)
			{
				player.sendMessage("This scheme has reached the maximum amount of dances/songs.");
				return;
			}
		}
		else
		{
			if (getBuffCount(schemeSkills) >= player.getStat().getMaxBuffCount())
			{
				player.sendMessage("This scheme has reached the maximum amount of buffs.");
				return;
			}
		}
		
		schemeSkills.add(params.skillId);
		player.sendMessage("Skill added to scheme.");
	}
	
	public void removeFromScheme(Player player, CommandParser.EditSchemeParams params)
	{
		List<Integer> schemeSkills = bufferTable.getScheme(player.getObjectId(), params.schemeName);
		if (schemeSkills == null)
		{
			return;
		}
		
		boolean removed = schemeSkills.remove(Integer.valueOf(params.skillId));
		player.sendMessage(removed ? "Skill removed from scheme." : "Skill was not in the scheme.");
	}
	
	public BuffCleanupResult cleanupBuffs(Player player)
	{
		int playerBuffsCount = player.getEffectList().getEffects().size();
		int summonBuffsCount = 0;
		
		player.stopAllEffects();
		
		Summon summon = player.getSummon();
		if (summon != null)
		{
			summonBuffsCount = summon.getEffectList().getEffects().size();
			summon.stopAllEffects();
		}
		
		StringBuilder message = new StringBuilder("Removed ");
		if (playerBuffsCount > 0)
		{
			message.append(playerBuffsCount).append(" buffs from you");
		}
		if (summonBuffsCount > 0)
		{
			if (playerBuffsCount > 0)
			{
				message.append(" and ");
			}
			message.append(summonBuffsCount).append(" buffs from your summon");
		}
		if ((playerBuffsCount == 0) && (summonBuffsCount == 0))
		{
			message.append("No buffs to remove");
		}
		
		return new BuffCleanupResult(message.toString(), playerBuffsCount, summonBuffsCount);
	}
	
	public void processHeal(Player player) throws InsufficientCurrencyException
	{
		if (player.getInventory().getInventoryItemCount(Config.BUFFER_ITEM_ID, -1) < Config.COMMUNITYBOARD_HEAL_PRICE)
		{
			throw new InsufficientCurrencyException(Config.COMMUNITYBOARD_HEAL_PRICE);
		}
		
		if (player.destroyItemByItemId(ItemProcessType.FEE, Config.BUFFER_ITEM_ID, Config.COMMUNITYBOARD_HEAL_PRICE, player, true))
		{
			player.setCurrentHp(player.getMaxHp());
			player.setCurrentMp(player.getMaxMp());
			player.setCurrentCp(player.getMaxCp());
			
			if (player.hasSummon())
			{
				Summon summon = player.getSummon();
				summon.setCurrentHp(summon.getMaxHp());
				summon.setCurrentMp(summon.getMaxMp());
				summon.setCurrentCp(summon.getMaxCp());
			}
			
			player.updateUserInfo();
			player.broadcastSocialAction(3);
		}
	}
	
	public void deleteScheme(Player player, String schemeName)
	{
		Map<String, List<Integer>> schemes = bufferTable.getPlayerSchemes(player.getObjectId());
		if (schemes != null)
		{
			schemes.remove(schemeName);
		}
	}
	
	public PartyBuffResult applyPartyBuffs(Player player, String schemeName) throws InsufficientCurrencyException, NoPartyException
	{
		if ((player.getParty() == null) || !player.isInParty())
		{
			throw new NoPartyException();
		}
		
		List<Integer> schemeSkills = bufferTable.getScheme(player.getObjectId(), schemeName);
		if ((schemeSkills == null) || schemeSkills.isEmpty())
		{
			throw new IllegalArgumentException("Scheme not found or empty");
		}
		
		// Filtra os jogadores ao alcance PRIMEIRO
		List<Player> playersInRange = player.getParty().getMembers().stream().filter(member -> (member != null) && member.isInsideRadius3D(player, Config.BUFFER_PARTY_RANGE)).collect(Collectors.toList());
		
		if (playersInRange.isEmpty())
		{
			return new PartyBuffResult("No party members are within range.", 0, 0);
		}
		
		// CORREÇÃO: Calcula o custo com base APENAS nos jogadores ao alcance
		int costPerPlayer = calculateSchemeCost(schemeSkills);
		int totalCost = costPerPlayer * playersInRange.size();
		
		if (player.getInventory().getInventoryItemCount(Config.BUFFER_ITEM_ID, -1) < totalCost)
		{
			throw new InsufficientCurrencyException(totalCost);
		}
		
		// Somente destrói os itens se o custo for maior que zero
		if (totalCost > 0)
		{
			player.destroyItemByItemId(ItemProcessType.FEE, Config.BUFFER_ITEM_ID, totalCost, player, true);
		}
		
		int successCount = 0;
		for (Player target : playersInRange)
		{
			// CORREÇÃO: Passa o 'player' como o caster
			if (applySchemeToPlayer(schemeSkills, player, target))
			{
				successCount++;
				if (target != player)
				{
					target.sendMessage("You received buffs from " + player.getName() + "'s scheme: " + schemeName);
				}
			}
		}
		
		return new PartyBuffResult("Applied " + schemeName + " to " + successCount + " party members. Cost: " + totalCost, successCount, totalCost);
	}
	
	// Métodos utilitários
	private boolean isValidSchemeName(String name)
	{
		return (name != null) && (name.length() >= 1) && (name.length() <= 14) && name.matches("[a-zA-Z0-9\\s.,\\-+!?]+");
	}
	
	private int calculateSchemeCost(List<Integer> skills)
	{
		if (Config.BUFFER_STATIC_BUFF_COST > 0)
		{
			return skills.size() * Config.BUFFER_STATIC_BUFF_COST;
		}
		
		int cost = 0;
		for (int skillId : skills)
		{
			BuffSkillHolder buff = bufferTable.getAvailableBuff(skillId);
			if (buff != null)
			{
				cost += buff.getPrice();
			}
		}
		return cost;
	}
	
	private int getBuffCount(List<Integer> skills)
	{
		return (int) skills.stream().map(skillId -> skillData.getSkill(skillId, 1)).filter(skill -> (skill != null) && !skill.isDance()).count();
	}
	
	private int getDanceCount(List<Integer> skills)
	{
		return (int) skills.stream().map(skillId -> skillData.getSkill(skillId, 1)).filter(skill -> (skill != null) && skill.isDance()).count();
	}
	
	private boolean isPetBuff(int skillId)
	{
		return false; // Implementar lógica específica
	}
	
	// Classes de resultado
	public static class BuffCleanupResult
	{
		public final String message;
		public final int playerBuffsRemoved;
		public final int summonBuffsRemoved;
		
		public BuffCleanupResult(String message, int playerBuffsRemoved, int summonBuffsRemoved)
		{
			this.message = message;
			this.playerBuffsRemoved = playerBuffsRemoved;
			this.summonBuffsRemoved = summonBuffsRemoved;
		}
		
		public String getMessage()
		{
			return message;
		}
	}
	
	public static class PartyBuffResult
	{
		public final String message;
		public final int playersBuffed;
		public final int totalCost;
		
		public PartyBuffResult(String message, int playersBuffed, int totalCost)
		{
			this.message = message;
			this.playersBuffed = playersBuffed;
			this.totalCost = totalCost;
		}
		
		public String getMessage()
		{
			return message;
		}
	}
}