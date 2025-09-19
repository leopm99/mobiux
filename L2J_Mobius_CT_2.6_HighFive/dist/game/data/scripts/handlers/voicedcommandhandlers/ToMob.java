/*
 * Copyright (C) 2020 L2J DataPack
 *
 * This file is part of L2J DataPack.
 *
 * L2J DataPack is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * L2J DataPack is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package handlers.voicedcommandhandlers; // Mantenha o seu pacote original

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.l2jmobius.Config;
import org.l2jmobius.commons.threads.ThreadPool;
import org.l2jmobius.gameserver.ai.Intention;
import org.l2jmobius.gameserver.data.SpawnTable;
import org.l2jmobius.gameserver.data.xml.ItemData;
import org.l2jmobius.gameserver.data.xml.NpcData;
import org.l2jmobius.gameserver.handler.IVoicedCommandHandler;
import org.l2jmobius.gameserver.managers.GrandBossManager;
import org.l2jmobius.gameserver.managers.SiegeManager;
import org.l2jmobius.gameserver.managers.ZoneManager;
import org.l2jmobius.gameserver.model.Location;
import org.l2jmobius.gameserver.model.Spawn;
import org.l2jmobius.gameserver.model.actor.Player;
import org.l2jmobius.gameserver.model.actor.templates.NpcTemplate;
import org.l2jmobius.gameserver.model.item.enums.ItemProcessType;
import org.l2jmobius.gameserver.model.zone.ZoneId;
import org.l2jmobius.gameserver.model.zone.type.NoSummonFriendZone;
import org.l2jmobius.gameserver.network.serverpackets.MagicSkillUse;
import org.l2jmobius.gameserver.network.serverpackets.SetupGauge;
import org.l2jmobius.gameserver.util.Broadcast;

// Verifique e ajuste os imports conforme a estrutura do seu emulador

/**
 * @author Gremlin (aprimorado por Gemini em 12 de setembro de 2025, com base no VCH_Wedding)
 */
public class ToMob implements IVoicedCommandHandler
{
	private static final String[] VOICED_COMMANDS =
	{
		Config.TOMOB_COMMAND
	};
	
	@Override
	public boolean onCommand(String command, Player activeChar, String target)
	{
		if (activeChar == null)
		{
			return false;
		}
		
		if (!Config.TOMOB_COMMAND_ENABLED)
		{
			activeChar.sendMessage("This command is disabled!");
			return false;
		}
		
		if (command.equalsIgnoreCase(VOICED_COMMANDS[0]))
		{
			if ((target == null) || target.isEmpty())
			{
				activeChar.sendMessage("Usage: ." + VOICED_COMMANDS[0] + " <monster_name>");
				return true;
			}
			
			final NpcTemplate mobTemplate = NpcData.getInstance().getTemplateByName(target);
			if (mobTemplate == null)
			{
				activeChar.sendMessage("Monster not found.");
				return true;
			}
			
			final Set<Spawn> spawns = SpawnTable.getInstance().getSpawns(mobTemplate.getId());
			if (spawns.isEmpty())
			{
				activeChar.sendMessage("This monster does not have a defined spawn location.");
				return true;
			}
			
			final List<Location> spawnLocations = new ArrayList<>(spawns);
			final Random rnd = new Random();
			final Location destination = spawnLocations.get(rnd.nextInt(spawnLocations.size()));
			
			// --- INÍCIO DAS VERIFICAÇÕES APRIMORADAS ---
			
			// Verificações no jogador (Caster)
			if (activeChar.isJailed() || activeChar.isDead() || activeChar.isInCombat() || activeChar.isInDuel() || activeChar.isInOlympiadMode() || activeChar.inObserverMode() || activeChar.isCursedWeaponEquipped() || activeChar.isFestivalParticipant())
			{
				activeChar.sendMessage("You cannot use this command right now.");
				return false;
			}
			// APRIMORADO: Verificações adicionais baseadas em Wedding.java
			if (GrandBossManager.getInstance().getZone(activeChar) != null)
			{
				activeChar.sendMessage("You cannot teleport from a Grand Boss zone.");
				return false;
			}
			if (activeChar.isCombatFlagEquipped())
			{
				activeChar.sendMessage("You cannot teleport while holding a Combat Flag.");
				return false;
			}
			if ((SiegeManager.getInstance().getSiege(activeChar) != null) && SiegeManager.getInstance().getSiege(activeChar).isInProgress())
			{
				activeChar.sendMessage("You cannot teleport while in a siege.");
				return false;
			}
			if (activeChar.isInParty() && activeChar.getParty().isInDimensionalRift())
			{
				activeChar.sendMessage("You cannot teleport from the Dimensional Rift.");
				return false;
			}
			if (activeChar.isInsideZone(ZoneId.NO_SUMMON_FRIEND))
			{
				activeChar.sendMessage("You are in an area which blocks teleporting.");
				return false;
			}
			// Remova a linha abaixo se não usar SunriseEvents
			if (activeChar.isOnEvent())
			{
				activeChar.sendMessage("You cannot teleport while participating in an event!");
				return false;
			}
			
			// APRIMORADO: Verificações na localização de destino
			if (GrandBossManager.getInstance().getZone(destination) != null)
			{
				activeChar.sendMessage("The monster is in a Grand Boss zone, teleportation is forbidden.");
				return false;
			}
			if ((SiegeManager.getInstance().getSiege(destination) != null) && SiegeManager.getInstance().getSiege(destination).isInProgress())
			{
				activeChar.sendMessage("The monster is in a siege zone, you cannot teleport there.");
				return false;
			}
			if (ZoneManager.getInstance().getZone(destination, NoSummonFriendZone.class) != null)
			{
				activeChar.sendMessage("The monster is in an area which blocks summoning.");
				return false;
			}
			
			// --- FIM DAS VERIFICAÇÕES APRIMORADAS ---
			
			final int teleportTimer = Config.TOMOB_TP_TIME * 1000;
			
			activeChar.getAI().setIntention(Intention.IDLE);
			activeChar.setTarget(activeChar);
			activeChar.disableAllSkills();
			
			final MagicSkillUse msu = new MagicSkillUse(activeChar, activeChar, 1050, 1, teleportTimer, 0);
			Broadcast.toSelfAndKnownPlayers(activeChar, msu);
			
			final SetupGauge sg = new SetupGauge(activeChar.getObjectId(), SetupGauge.BLUE, teleportTimer);
			activeChar.sendPacket(sg);
			
			final EscapeFinalizer ef = new EscapeFinalizer(activeChar, destination);
			ThreadPool.schedule(ef, teleportTimer);
			
			if (!Config.TOMOB_FREE_TP)
			{
				final String itemName = ItemData.getInstance().getTemplate(Config.TOMOB_TP_ITEM_ID).getName();
				if (activeChar.destroyItemByItemId(ItemProcessType.FEE, Config.TOMOB_TP_ITEM_ID, Config.TOMOB_TP_ITEM_COUNT, activeChar, true))
				{
					activeChar.sendMessage(Config.TOMOB_TP_ITEM_ID + " " + itemName + " has been consumed.");
				}
				else
				{
					activeChar.sendMessage("You do not have enough " + itemName + ".");
					activeChar.enableAllSkills();
					return false;
				}
			}
			
			activeChar.sendMessage("Teleporting to " + mobTemplate.getName() + "'s zone...");
		}
		return true;
	}
	
	static class EscapeFinalizer implements Runnable
	{
		private final Player _activeChar;
		private final Location _destination;
		
		EscapeFinalizer(Player activeChar, Location destination)
		{
			_activeChar = activeChar;
			_destination = destination;
		}
		
		// Bloco corrigido
		@Override
		public void run()
		{
			if ((_activeChar == null) || _activeChar.isDead())
			{
				return;
			}
			
			// APRIMORADO: Verificação final de segurança, como em Wedding.java
			if ((SiegeManager.getInstance().getSiege(_destination) != null) && SiegeManager.getInstance().getSiege(_destination).isInProgress())
			{
				_activeChar.sendMessage("The destination is in a siege, teleportation has been cancelled.");
				_activeChar.enableAllSkills();
				return;
			}
			
			// A linha problemática foi removida. O ZoneManager cuidará do status do jogador.
			_activeChar.enableAllSkills();
			_activeChar.teleToLocation(_destination);
		}
		
	}
	
	@Override
	public String[] getCommandList()
	{
		return VOICED_COMMANDS;
	}
}