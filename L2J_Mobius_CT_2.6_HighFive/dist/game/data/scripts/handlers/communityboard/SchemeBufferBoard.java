package handlers.communityboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.logging.Logger;

import org.l2jmobius.Config;
import org.l2jmobius.gameserver.data.SchemeBufferTable;
import org.l2jmobius.gameserver.data.xml.ItemData;
import org.l2jmobius.gameserver.data.xml.SkillData;
import org.l2jmobius.gameserver.handler.CommunityBoardHandler;
import org.l2jmobius.gameserver.handler.IParseBoardHandler;
import org.l2jmobius.gameserver.model.actor.Player;
import org.l2jmobius.gameserver.model.actor.holders.npc.BuffSkillHolder;
import org.l2jmobius.gameserver.model.item.ItemTemplate;
import org.l2jmobius.gameserver.model.skill.Skill;
import org.l2jmobius.gameserver.model.zone.ZoneId;

import handlers.communityboard.buffer.BuffService;
import handlers.communityboard.buffer.BuffService.BuffCleanupResult;
import handlers.communityboard.buffer.BuffService.PartyBuffResult;
import handlers.communityboard.buffer.CommandParser;
import handlers.communityboard.buffer.CommandParser.ApplyBuffParams;
import handlers.communityboard.buffer.CommandParser.EditSchemeParams;
import handlers.communityboard.buffer.HtmlBuilder;
import handlers.communityboard.buffer.exceptions.DuplicateSchemeException;
import handlers.communityboard.buffer.exceptions.InsufficientCurrencyException;
import handlers.communityboard.buffer.exceptions.InvalidCommandException;
import handlers.communityboard.buffer.exceptions.InvalidSchemeNameException;
import handlers.communityboard.buffer.exceptions.NoPartyException;
import handlers.communityboard.buffer.exceptions.SchemeLimitException;

public class SchemeBufferBoard implements IParseBoardHandler
{
	// Comandos suportados
	private static final String[] COMMANDS =
	{
		"_bbsbuffcustom",
		"_bbsbuffcustom;category",
		"_bbsbuffcustom;applybuff",
		"_bbsbuffcustom;applygroup",
		"_bbsbuffcustom;scheme",
		"_bbsbuffcustom;managescheme",
		"_bbsbuffcustom;createscheme",
		"_bbsbuffcustom;deletescheme",
		"_bbsbuffcustom;addtoscheme",
		"_bbsbuffcustom;removefromscheme",
		"_bbsbuffcustom;applyscheme",
		"_bbsbuffcustom;editscheme",
		"_bbsbuffcustom;heal",
		"_bbsbuffcustom;cleanup",
		"_bbsbuffcustom;applypartybuffs",
		"_bbsbuffcustom;applypartybuffs;confirm"
	};
	
	public static final Logger LOGGER = Logger.getLogger(SchemeBufferBoard.class.getName());
	
	// Instâncias e cache
	private final SchemeBufferTable bufferTable = SchemeBufferTable.getInstance();
	private final SkillData skillData = SkillData.getInstance();
	private final HtmlBuilder htmlBuilder = new HtmlBuilder();
	private final BuffService buffService = new BuffService();
	
	// Cache de dados estáticos
	private final List<String> categoriesCache = new ArrayList<>();
	private final Map<String, List<Integer>> skillsByCategoryCache = new HashMap<>();
	private long lastCacheRefresh = 0;
	private static final long CACHE_REFRESH_INTERVAL = 300000; // 5 minutos
	
	// Mapa de handlers de comandos
	private final Map<String, BiConsumer<String, Player>> commandHandlers = new HashMap<>();
	
	public SchemeBufferBoard()
	{
		initializeCommandHandlers();
		refreshCache();
	}
	
	private void initializeCommandHandlers()
	{
		// HANDLERS MAIS ESPECÍFICOS PRIMEIRO (mais longos)
		commandHandlers.put("_bbsbuffcustom;deletescheme;confirm", (cmd, player) -> confirmSchemeDeletion(player, CommandParser.getToken(cmd, 3)));
		commandHandlers.put("_bbsbuffcustom;applypartybuffs;confirm", (cmd, player) -> applyPartyBuffs(cmd, player));
		
		// Handlers específicos normais
		commandHandlers.put("_bbsbuffcustom;managescheme", (cmd, player) -> manageScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;applyscheme", (cmd, player) -> applyScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;createscheme", (cmd, player) -> createScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;deletescheme", (cmd, player) -> deleteScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;addtoscheme", (cmd, player) -> addToScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;removefromscheme", (cmd, player) -> removeFromScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;editscheme", (cmd, player) -> editScheme(cmd, player));
		commandHandlers.put("_bbsbuffcustom;applypartybuffs", (cmd, player) -> handlePartyBuffs(cmd, player));
		commandHandlers.put("_bbsbuffcustom;category", (cmd, player) -> processCategorySelection(cmd, player));
		commandHandlers.put("_bbsbuffcustom;applybuff", (cmd, player) -> applySingleBuff(cmd, player));
		commandHandlers.put("_bbsbuffcustom;cleanup", (cmd, player) -> cleanupBuffs(player));
		commandHandlers.put("_bbsbuffcustom;heal", (cmd, player) -> processHeal(player));
		commandHandlers.put("_bbsbuffcustom;scheme", (cmd, player) -> showSchemeMenu(player));
		
		// Handler genérico por último
		commandHandlers.put("_bbsbuffcustom", (cmd, player) -> showMainMenu(player));
	}
	
	@Override
	public String[] getCommandList()
	{
		return COMMANDS;
	}
	
	@Override
	public boolean onCommand(String command, Player player)
	{
		try
		{
			if (!validatePlayerState(player))
			{
				return false;
			}
			
			refreshCacheIfNeeded();
			
			// Ordena handlers por length (mais longos primeiro)
			List<String> sortedHandlers = new ArrayList<>(commandHandlers.keySet());
			sortedHandlers.sort((a, b) -> Integer.compare(b.length(), a.length()));
			
			for (String handlerKey : sortedHandlers)
			{
				if (command.startsWith(handlerKey))
				{
					commandHandlers.get(handlerKey).accept(command, player);
					return true;
				}
			}
			
			return false;
		}
		catch (Exception e)
		{
			player.sendMessage("An error occurred while processing your request.");
			logError("Error processing command: " + command, e);
			return false;
		}
	}
	
	private boolean validatePlayerState(Player player)
	{
		if (Config.COMMUNITYBOARD_COMBAT_DISABLED && (player.isCastingNow() || player.isInCombat() || player.isInDuel() || player.isInOlympiadMode() || player.isInsideZone(ZoneId.SIEGE) || player.isAlikeDead() || player.isOnEvent()))
		{
			player.sendMessage("Cannot use buff system in combat.");
			return false;
		}
		
		if (Config.COMMUNITYBOARD_KARMA_DISABLED && (player.getKarma() > 0))
		{
			player.sendMessage("Players with karma cannot use the buff system.");
			return false;
		}
		
		if (Config.COMMUNITYBOARD_PEACE_ONLY && !player.isInsideZone(ZoneId.PEACE))
		{
			player.sendMessage("Buff system can only be used in peace zone.");
			return false;
		}
		
		return true;
	}
	
	private void refreshCacheIfNeeded()
	{
		long currentTime = System.currentTimeMillis();
		if ((currentTime - lastCacheRefresh) > CACHE_REFRESH_INTERVAL)
		{
			refreshCache();
		}
	}
	
	private void refreshCache()
	{
		categoriesCache.clear();
		skillsByCategoryCache.clear();
		
		categoriesCache.addAll(bufferTable.getSkillTypes());
		for (String category : categoriesCache)
		{
			skillsByCategoryCache.put(category, bufferTable.getSkillsIdsByType(category));
		}
		
		lastCacheRefresh = System.currentTimeMillis();
	}
	
	// Métodos principais de funcionalidade
	private void showMainMenu(Player player)
	{
		HtmlBuilder html = htmlBuilder.create().center().addHeader("Advanced Buff System", "CDB67F", "hs12").addLineBreak(2);
		
		// Botão Manage Schemes
		html.addButton("Manage Schemes", "_bbsbuffcustom;scheme", 200, 30);
		
		// Botão Single Buffs (primeira categoria disponível)
		if (!categoriesCache.isEmpty())
		{
			String firstCategory = categoriesCache.get(0);
			html.addButton("Single Buffs", "_bbsbuffcustom;category;" + firstCategory, 200, 30);
		}
		
		// Botão Cancel Buffs
		html.addButton("Cancel Buffs", "_bbsbuffcustom;cleanup", 200, 30);
		
		// Botão Heal
		html.addButton("Heal", "_bbsbuffcustom;heal", 200, 30, "L2UI_CT1.OlympiadWnd_DF_Reward");
		
		// Botão Back
		html.addLineBreak().addButton("Back", "_bbshome", 150, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private void processCategorySelection(String command, Player player)
	{
		String categoryName = CommandParser.getToken(command, 2);
		if (categoryName.isEmpty() || !categoriesCache.contains(categoryName))
		{
			player.sendMessage("Invalid category.");
			showMainMenu(player);
			return;
		}
		
		showCategoryBuffs(player, categoryName);
	}
	
	private void showCategoryBuffs(Player player, String category)
	{
		HtmlBuilder html = htmlBuilder.create().center().addHeader(category + " Buffs", "CDB67F", "hs12").addLineBreak();
		
		// Custo padrão
		html.addText("Cost: " + getDefaultBuffPrice() + " " + getCurrencyName(), "FFFF00").addLineBreak(2);
		
		// Navegação entre categorias
		html.addCategoryNavigation(categoriesCache, category, "_bbsbuffcustom;category;");
		
		// Lista de buffs
		List<Integer> buffIds = skillsByCategoryCache.getOrDefault(category, Collections.emptyList());
		html.addBuffGrid(buffIds, this::createBuffCard);
		
		// Botão Back
		html.addLineBreak().addButton("Back", "_bbsbuffcustom", 150, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private String createBuffCard(int skillId)
	{
		BuffSkillHolder buff = bufferTable.getAvailableBuff(skillId);
		if (buff == null)
		{
			return "";
		}
		
		Skill skill = skillData.getSkill(buff.getId(), buff.getLevel());
		if (skill == null)
		{
			return "";
		}
		
		String skillIcon = ((skill.getIcon() != null) && !skill.getIcon().isEmpty()) ? skill.getIcon() : "Icon.skill0000";
		
		return htmlBuilder.createBuffCard(skillIcon, skill.getName(), "_bbsbuffcustom;applybuff;" + buff.getId() + ";" + buff.getLevel() + ";" + Config.BUFFER_ITEM_ID + ";" + getDefaultBuffPrice(), 300);
	}
	
	private void applySingleBuff(String command, Player player)
	{
		try
		{
			ApplyBuffParams params = CommandParser.parseApplyBuffCommand(command);
			buffService.applySingleBuff(player, params);
			
		}
		catch (InvalidCommandException e)
		{
			player.sendMessage("Invalid command format.");
		}
		catch (InsufficientCurrencyException e)
		{
			player.sendMessage("Not enough currency!");
		}
		catch (Exception e)
		{
			player.sendMessage("Error applying buff.");
			logError("Error applying buff", e);
		}
	}
	
	private void showSchemeMenu(Player player)
	{
		HtmlBuilder html = htmlBuilder.create().center().addHeader("Manage Buff Schemes", "LEVEL").addLineBreak();
		
		// Botão Create New Scheme
		html.addButton("Create New Scheme", "_bbsbuffcustom;createscheme", 200, 30, "L2UI_CT1.OlympiadWnd_DF_Reward");
		
		// Lista de esquemas existentes
		Map<String, List<Integer>> schemes = bufferTable.getPlayerSchemes(player.getObjectId());
		if ((schemes != null) && !schemes.isEmpty())
		{
			for (String schemeName : schemes.keySet())
			{
				html.addButton(schemeName, "_bbsbuffcustom;managescheme;" + schemeName, 200, 30, "L2UI_CT1.OlympiadWnd_DF_Fight3None");
			}
		}
		
		// Botão Back
		html.addLineBreak().addButton("Back", "_bbsbuffcustom", 150, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private void applyScheme(String command, Player player)
	{
		String schemeName = CommandParser.getToken(command, 2);
		
		if (!validateSchemeExists(player, schemeName))
		{
			return;
		}
		
		try
		{
			buffService.applyScheme(player, schemeName);
			player.sendMessage("Scheme '" + schemeName + "' applied successfully!");
		}
		catch (InsufficientCurrencyException e)
		{
			player.sendMessage("Not enough currency! Needed: " + e.getRequiredAmount());
		}
		catch (Exception e)
		{
			player.sendMessage("Error applying scheme.");
			logError("Error applying scheme: " + schemeName, e);
		}
	}
	
	private void createScheme(String command, Player player)
	{
		String schemeName = CommandParser.getToken(command, 2);
		
		schemeName = schemeName.trim();
		
		if (schemeName.isEmpty())
		{
			showSchemeNameInput(player);
			return;
		}
		
		try
		{
			buffService.createScheme(player, schemeName);
			player.sendMessage("Scheme '" + schemeName + "' created successfully!");
			editScheme("_bbsbuffcustom;editscheme;Buffs;" + schemeName + ";1", player);
		}
		catch (InvalidSchemeNameException e)
		{
			player.sendMessage(e.getMessage());
			showSchemeNameInput(player);
		}
		catch (SchemeLimitException e)
		{
			player.sendMessage(e.getMessage());
			showSchemeMenu(player);
		}
		catch (DuplicateSchemeException e)
		{
			player.sendMessage(e.getMessage());
			showSchemeNameInput(player);
		}
	}
	
	private void manageScheme(String command, Player player)
	{
		String schemeName = CommandParser.getToken(command, 2);
		int page = CommandParser.getIntToken(command, 3, 1);
		
		if (!validateSchemeExists(player, schemeName))
		{
			return;
		}
		
		HtmlBuilder html = htmlBuilder.create().center().addHeader(schemeName, "CDB67F", "hs12").addLineBreak();
		
		// Botões de ação
		html.addSchemeActionButtons(schemeName);
		
		// Lista de skills do esquema
		List<Integer> skills = bufferTable.getScheme(player.getObjectId(), schemeName);
		
		if ((skills != null) && !skills.isEmpty())
		{
			// Configuração de paginação
			int skillsPerPage = 10;
			int maxPage = (int) Math.ceil((double) skills.size() / skillsPerPage);
			page = Math.max(1, Math.min(page, maxPage));
			
			int start = (page - 1) * skillsPerPage;
			int end = Math.min(start + skillsPerPage, skills.size());
			
			html.addText("Skills in this scheme:", "LEVEL").addLineBreak();
			
			// Navegação de páginas (topo)
			if (maxPage > 1)
			{
				addPaginationControls(html, schemeName, page, maxPage, "managescheme");
				html.addLineBreak();
			}
			
			html.append("<table width=500>").addLineBreak();
			
			int count = 0;
			for (int i = start; i < end; i++)
			{
				int skillId = skills.get(i);
				String card = createSchemeSkillCard(skillId, schemeName, page);
				
				if (!card.isEmpty())
				{
					if ((count % 2) == 0)
					{
						html.append("<tr>");
					}
					html.append("<td width=250 align=center valign=top>").append(card).append("</td>");
					if (((count % 2) == 1) || (i == (end - 1)))
					{
						html.append("</tr>");
					}
					count++;
				}
			}
			
			html.append("</table>");
		}
		else
		{
			html.addText("This scheme is empty", "AAAAAA").addLineBreak().addText("Use 'Edit Skills' to add buffs to this scheme", "AAAAAA", "-2").addLineBreak();
		}
		
		// Botão Delete Scheme
		html.addLineBreak().append("<table width=600><tr>");
		html.append("<td width=120 align=center>");
		html.addButton("Delete Scheme", "_bbsbuffcustom;deletescheme;" + schemeName, 160, 30, "L2UI_CT1.OlympiadWnd_DF_Info");
		html.append("</td>");
		
		// Botão Back to Schemes
		html.append("<td width=120 align=center>");
		html.addButton("Back to Schemes", "_bbsbuffcustom;scheme", 160, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		html.append("</td>");
		html.append("</tr></table><br>");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	// Método auxiliar para controles de paginação
	private void addPaginationControls(HtmlBuilder html, String schemeName, int currentPage, int maxPage, String command)
	{
		html.append("<table width=300><tr>");
		
		// Botão Previous
		if (currentPage > 1)
		{
			html.append("<td width=100 align=left>");
			html.addButton("Previous", "_bbsbuffcustom;" + command + ";" + schemeName + ";" + (currentPage - 1), 80, 20);
			html.append("</td>");
		}
		else
		{
			html.append("<td width=100></td>");
		}
		
		// Indicador de página
		html.append("<td width=100 align=center>");
		html.append("<font color=\"LEVEL\">Page ").append(String.valueOf(currentPage)).append("/").append(String.valueOf(maxPage)).append("</font>");
		html.append("</td>");
		
		// Botão Next
		if (currentPage < maxPage)
		{
			html.append("<td width=100 align=right>");
			html.addButton("Next", "_bbsbuffcustom;" + command + ";" + schemeName + ";" + (currentPage + 1), 80, 20);
			html.append("</td>");
		}
		else
		{
			html.append("<td width=100></td>");
		}
		
		html.append("</tr></table>");
	}
	
	// Método createSchemeSkillCard atualizado
	private String createSchemeSkillCard(int skillId, String schemeName, int page)
	{
		BuffSkillHolder buff = bufferTable.getAvailableBuff(skillId);
		if (buff == null)
		{
			return "";
		}
		
		Skill skill = skillData.getSkill(buff.getId(), buff.getLevel());
		if (skill == null)
		{
			return "";
		}
		
		return htmlBuilder.createSkillCard(skill.getIcon(), skill.getName(), buff.getLevel(), "_bbsbuffcustom;removefromscheme;" + schemeName + ";" + skillId + ";Buffs;" + page, "Remove", 240, "L2UI_CT1.Button_DF.Gauge_DF_Attribute_Dark");
	}
	
	private void showSchemeNameInput(Player player)
	{
		HtmlBuilder html = htmlBuilder.create().center().addHeader("Create New Scheme", "CDB67F", "hs12").addLineBreak(4).addText("Enter scheme name (max 14 chars):", "LEVEL").addLineBreak().addInputField("scheme_name", 120, 20).addLineBreak(2).addButton("Create", "_bbsbuffcustom;createscheme; $scheme_name", 100, 30, "L2UI_CT1.OlympiadWnd_DF_HeroConfirm").addButton("Cancel", "_bbsbuffcustom;scheme", 100, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private void editScheme(String command, Player player)
	{
		String groupType = CommandParser.getToken(command, 2);
		String schemeName = CommandParser.getToken(command, 3);
		int page = CommandParser.getIntToken(command, 4, 1);
		
		if (!validateSchemeExists(player, schemeName))
		{
			return;
		}
		
		showEditSchemeWindow(player, groupType, schemeName, page);
	}
	
	private void showEditSchemeWindow(Player player, String groupType, String schemeName, int page)
	{
		List<Integer> schemeSkills = bufferTable.getScheme(player.getObjectId(), schemeName);
		
		HtmlBuilder html = htmlBuilder.create().center().addHeader("Edit Scheme: " + schemeName, "CDB67F", "hs12").addLineBreak();
		
		// Contagem de buffs e dances
		int buffCount = getCountOf(schemeSkills, false);
		int danceCount = getCountOf(schemeSkills, true);
		html.addText(buffCount + " / " + player.getStat().getMaxBuffCount() + " buffs, " + danceCount + " / " + Config.DANCES_MAX_AMOUNT + " dances/songs", "LEVEL").addLineBreak(2);
		
		// Navegação entre tipos (CORRIGIDA)
		html.addTypesNavigation(categoriesCache, groupType, schemeName);
		
		// Lista de skills com PAGINAÇÃO (NOVO) - MUDANÇA AQUI
		List<Integer> skills = skillsByCategoryCache.getOrDefault(groupType, Collections.emptyList());
		html.addEditableBuffsGrid(skills, schemeName, groupType, page, skillId ->
		{
			BuffSkillHolder buff = bufferTable.getAvailableBuff(skillId);
			Skill skill = skillData.getSkill(skillId, buff != null ? buff.getLevel() : 1);
			if (skill != null)
			{
				boolean isInScheme = schemeSkills.contains(skillId);
				return createEditSkillCard(buff, skill, isInScheme, schemeName, groupType, page);
			}
			return "";
		});
		
		// Botão Back
		html.addLineBreak().addButton("Back to Schemes", "_bbsbuffcustom;scheme", 160, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private String createEditSkillCard(BuffSkillHolder buff, Skill skill, boolean isInScheme, String schemeName, String groupType, int page)
	{
		String action = isInScheme ? "_bbsbuffcustom;removefromscheme;" + schemeName + ";" + buff.getId() + ";" + groupType + ";" + page : "_bbsbuffcustom;addtoscheme;" + schemeName + ";" + buff.getId() + ";" + groupType + ";" + page;
		
		String buttonText = isInScheme ? "Remove" : "Add";
		String buttonStyle = isInScheme ? "L2UI_CT1.Button_DF.Gauge_DF_Attribute_Water" : "L2UI_CT1.Button_DF.Gauge_DF_Attribute_Dark";
		
		return htmlBuilder.createSkillCard(skill.getIcon(), skill.getName(), buff.getLevel(), action, buttonText, 280, buttonStyle);
	}
	
	private void addToScheme(String command, Player player)
	{
		try
		{
			EditSchemeParams params = CommandParser.parseEditSchemeCommand(command);
			buffService.addToScheme(player, params);
			editScheme("_bbsbuffcustom;editscheme;" + params.groupType + ";" + params.schemeName + ";" + params.page, player);
		}
		catch (Exception e)
		{
			player.sendMessage("Error adding skill to scheme.");
			logError("Error adding to scheme", e);
		}
	}
	
	private void removeFromScheme(String command, Player player)
	{
		try
		{
			EditSchemeParams params = CommandParser.parseEditSchemeCommand(command);
			buffService.removeFromScheme(player, params);
			editScheme("_bbsbuffcustom;editscheme;" + params.groupType + ";" + params.schemeName + ";" + params.page, player);
		}
		catch (Exception e)
		{
			player.sendMessage("Error removing skill from scheme.");
			logError("Error removing from scheme", e);
		}
	}
	
	private void cleanupBuffs(Player player)
	{
		try
		{
			BuffCleanupResult result = buffService.cleanupBuffs(player);
			player.sendMessage(result.getMessage());
			showMainMenu(player);
		}
		catch (Exception e)
		{
			player.sendMessage("Error cleaning up buffs.");
			logError("Error cleaning up buffs", e);
		}
	}
	
	private void processHeal(Player player)
	{
		try
		{
			buffService.processHeal(player);
			player.sendMessage("You have been fully healed!");
			showMainMenu(player);
		}
		catch (InsufficientCurrencyException e)
		{
			player.sendMessage("Not enough " + getCurrencyName() + "! Needed: " + Config.COMMUNITYBOARD_HEAL_PRICE);
			showMainMenu(player);
		}
		catch (Exception e)
		{
			player.sendMessage("Error during healing.");
			logError("Error during healing", e);
		}
	}
	
	private void deleteScheme(String command, Player player)
	{
		String token3 = CommandParser.getToken(command, 3);
		
		if ("confirm".equals(token3))
		{
			// Formato: _bbsbuffcustom;deletescheme;confirm;NOME_DO_ESQUEMA
			String schemeName = CommandParser.getToken(command, 4);
			confirmSchemeDeletion(player, schemeName);
		}
		else
		{
			// Formato: _bbsbuffcustom;deletescheme;NOME_DO_ESQUEMA
			String schemeName = CommandParser.getToken(command, 2);
			processSchemeDeletion(player, schemeName);
		}
	}
	
	private void processSchemeDeletion(Player player, String schemeName)
	{
		if (!validateSchemeExists(player, schemeName))
		{
			return;
		}
		showDeleteConfirmation(player, schemeName);
	}
	
	private void confirmSchemeDeletion(Player player, String schemeName)
	{
		try
		{
			buffService.deleteScheme(player, schemeName);
			player.sendMessage("Scheme '" + schemeName + "' has been deleted successfully.");
			showSchemeMenu(player);
		}
		catch (Exception e)
		{
			player.sendMessage("Error deleting scheme.");
			logError("Error deleting scheme: " + schemeName, e);
		}
	}
	
	private void handlePartyBuffs(String command, Player player)
	{
		if (command.contains("confirm"))
		{
			applyPartyBuffs(command, player);
		}
		else
		{
			showPartyBuffsSelection(player);
		}
	}
	
	private void showPartyBuffsSelection(Player player)
	{
		if (!player.isInParty())
		{
			player.sendMessage("You must be in a party to use this feature.");
			showSchemeMenu(player);
			return;
		}
		
		Map<String, List<Integer>> schemes = bufferTable.getPlayerSchemes(player.getObjectId());
		if ((schemes == null) || schemes.isEmpty())
		{
			player.sendMessage("You don't have any schemes created.");
			showSchemeMenu(player);
			return;
		}
		
		HtmlBuilder html = htmlBuilder.create().center().addHeader("Buff Party", "CDB67F", "hs12").addLineBreak(2).addText("Select a scheme to apply to your party:", "LEVEL").addLineBreak();
		
		for (Map.Entry<String, List<Integer>> entry : schemes.entrySet())
		{
			String schemeName = entry.getKey();
			int cost = calculateSchemeCost(entry.getValue());
			html.addButton(schemeName + " - " + cost + " " + getCurrencyName(), "_bbsbuffcustom;applypartybuffs;confirm;" + schemeName, 200, 30, "L2UI_CT1.OlympiadWnd_DF_Fight3None");
		}
		
		html.addLineBreak().addText("Buffs will be applied to all party members within " + Config.BUFFER_PARTY_RANGE + " range", "AAAAAA").addLineBreak().addButton("Cancel", "_bbsbuffcustom;scheme", 150, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private void applyPartyBuffs(String command, Player player)
	{
		String schemeName = CommandParser.getToken(command, 3);
		
		try
		{
			PartyBuffResult result = buffService.applyPartyBuffs(player, schemeName);
			player.sendMessage(result.getMessage());
			showSchemeMenu(player);
		}
		catch (InsufficientCurrencyException e)
		{
			player.sendMessage("Not enough " + getCurrencyName() + "! Needed: " + e.getRequiredAmount());
			showPartyBuffsSelection(player);
		}
		catch (NoPartyException e)
		{
			player.sendMessage("You are no longer in a party.");
			showSchemeMenu(player);
		}
		catch (Exception e)
		{
			player.sendMessage("Error applying party buffs.");
			logError("Error applying party buffs", e);
		}
	}
	
	// Métodos utilitários
	private boolean validateSchemeExists(Player player, String schemeName)
	{
		String trimmedName = schemeName.trim();
		
		Map<String, List<Integer>> schemes = bufferTable.getPlayerSchemes(player.getObjectId());
		if ((schemes == null) || !schemes.containsKey(trimmedName))
		{
			player.sendMessage("Scheme '" + trimmedName + "' does not exist.");
			showSchemeMenu(player);
			return false;
		}
		return true;
	}
	
	private int getDefaultBuffPrice()
	{
		return Config.BUFFER_DEFAULT_PRICE > 0 ? Config.BUFFER_DEFAULT_PRICE : 1000;
	}
	
	private String getCurrencyName()
	{
		try
		{
			ItemTemplate item = ItemData.getInstance().getTemplate(Config.BUFFER_ITEM_ID);
			return item != null ? item.getName() : "Adena";
		}
		catch (Exception e)
		{
			return "Adena";
		}
	}
	
	private int getCountOf(List<Integer> skills, boolean dances)
	{
		int count = 0;
		for (int skillId : skills)
		{
			Skill skill = skillData.getSkill(skillId, 1);
			if ((skill != null) && (skill.isDance() == dances))
			{
				count++;
			}
		}
		return count;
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
	
	private void showDeleteConfirmation(Player player, String schemeName)
	{
		List<Integer> schemeSkills = bufferTable.getScheme(player.getObjectId(), schemeName);
		
		HtmlBuilder html = htmlBuilder.create().center().addHeader("Delete Scheme", "CDB67F", "hs12").addLineBreak(2).addText("Are you sure you want to delete scheme:", "FF5555").addLineBreak().addText(schemeName, "LEVEL").addLineBreak().addText("Contains " + schemeSkills.size() + " skills", "AAAAAA").addLineBreak(2).addButton("Yes, Delete", "_bbsbuffcustom;deletescheme;confirm;" + schemeName, 120, 30, "L2UI_CT1.OlympiadWnd_DF_Back").addButton("Cancel", "_bbsbuffcustom;managescheme;" + schemeName, 100, 30, "L2UI_CT1.OlympiadWnd_DF_Watch");
		
		CommunityBoardHandler.separateAndSend(html.build(), player);
	}
	
	private void logError(String message, Exception e)
	{
		// Implementar logging adequado
		LOG.info(message + ": " + e.getMessage());
		e.printStackTrace();
	}
}