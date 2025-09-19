package handlers.communityboard.buffer;

import java.util.List;
import java.util.function.Function;

import org.l2jmobius.gameserver.model.actor.Player;

public class HtmlBuilder
{
	private final StringBuilder sb;
	
	public HtmlBuilder()
	{
		this.sb = new StringBuilder();
	}
	
	public HtmlBuilder create()
	{
		sb.setLength(0);
		sb.append("<html><body><br><br>");
		return this;
	}
	
	public HtmlBuilder center()
	{
		sb.append("<center>");
		return this;
	}
	
	public HtmlBuilder addHeader(String text, String color, String font)
	{
		sb.append("<font name=\"").append(font).append("\" color=\"").append(color).append("\">").append(escapeHtml(text)).append("</font><br>");
		return this;
	}
	
	public HtmlBuilder addHeader(String text, String color)
	{
		sb.append("<font color=\"").append(color).append("\">").append(escapeHtml(text)).append("</font><br>");
		return this;
	}
	
	public HtmlBuilder addText(String text, String color)
	{
		sb.append("<font color=\"").append(color).append("\">").append(escapeHtml(text)).append("</font>");
		return this;
	}
	
	public HtmlBuilder addText(String text, String color, String size)
	{
		sb.append("<font color=\"").append(color).append("\"");
		if (size != null)
		{
			sb.append(" size=\"").append(size).append("\"");
		}
		sb.append(">").append(escapeHtml(text)).append("</font>");
		return this;
	}
	
	public HtmlBuilder addLineBreak()
	{
		sb.append("<br>");
		return this;
	}
	
	public HtmlBuilder addLineBreak(int count)
	{
		for (int i = 0; i < count; i++)
		{
			sb.append("<br>");
		}
		return this;
	}
	
	public HtmlBuilder addButton(String value, String action, int width, int height)
	{
		return addButton(value, action, width, height, "L2UI_CT1.Button_DF");
	}
	
	public HtmlBuilder addButton(String value, String action, int width, int height, String style)
	{
		sb.append("<button value=\"").append(escapeHtml(value)).append("\" action=\"bypass -h ").append(escapeHtml(action)).append("\" width=").append(width).append(" height=").append(height).append(" back=\"").append(style).append("_Down\" fore=\"").append(style).append("\">");
		return this;
	}
	
	public HtmlBuilder addInputField(String varName, int width, int height)
	{
		sb.append("<edit var=\"").append(varName).append("\" width=").append(width).append(" height=").append(height).append(">");
		return this;
	}
	
	public HtmlBuilder addCategoryNavigation(List<String> categories, String currentCategory, String baseAction)
	{
		sb.append("<table width=650><tr>");
		for (String category : categories)
		{
			sb.append("<td align=center>");
			if (category.equals(currentCategory))
			{
				sb.append("<font color=\"LEVEL\">[").append(escapeHtml(category)).append("]</font>");
			}
			else
			{
				addButton(category, baseAction + category, 90, 20);
			}
			sb.append("</td>");
		}
		sb.append("</tr></table><br>");
		return this;
	}
	
	public HtmlBuilder addBuffGrid(List<Integer> buffIds, Function<Integer, String> buffCardCreator)
	{
		if (buffIds.isEmpty())
		{
			sb.append("<font color=\"AAAAAA\">No buffs available in this category</font>");
			return this;
		}
		
		sb.append("<table width=650>");
		int count = 0;
		for (int skillId : buffIds)
		{
			String card = buffCardCreator.apply(skillId);
			if (!card.isEmpty())
			{
				if ((count % 2) == 0)
				{
					sb.append("<tr>");
				}
				sb.append("<td width=325 align=center valign=top>").append(card).append("</td>");
				if (((count % 2) == 1) || (count == (buffIds.size() - 1)))
				{
					sb.append("</tr>");
				}
				count++;
			}
		}
		sb.append("</table>");
		return this;
	}
	
	public HtmlBuilder addSchemeActionButtons(String schemeName)
	{
		sb.append("<table width=600><tr>");
		
		// Botão Buff Me
		sb.append("<td width=120 align=center>");
		addButton("Buff Me", "_bbsbuffcustom;applyscheme;" + schemeName, 110, 30, "L2UI_CT1.OlympiadWnd_DF_HeroConfirm");
		sb.append("</td>");
		
		// Botão Buff Party
		sb.append("<td width=120 align=center>");
		addButton("Buff Party", "_bbsbuffcustom;applypartybuffs", 120, 30, "L2UI_CT1.OlympiadWnd_DF_Fight3None");
		sb.append("</td>");
		
		// Botão Edit Skills
		sb.append("<td width=120 align=center>");
		addButton("Edit Buffs", "_bbsbuffcustom;editscheme;Buffs;" + schemeName + ";1", 130, 30, "L2UI_CT1.OlympiadWnd_DF_Info");
		sb.append("</td>");
		
		// Botão Heal
		sb.append("<td width=120 align=center>");
		addButton("Heal", "_bbsbuffcustom;heal;" + schemeName, 100, 30, "L2UI_CT1.OlympiadWnd_DF_Back");
		sb.append("</td>");
		
		sb.append("</tr></table><br>");
		return this;
	}
	
	public HtmlBuilder addSchemeSkillsList(List<Integer> skills, String schemeName, int page, Function<Integer, String> skillCardCreator)
	{
		if ((skills == null) || skills.isEmpty())
		{
			sb.append("<font color=\"AAAAAA\">This scheme is empty</font><br>");
			sb.append("<font color=\"AAAAAA\" size=\"-2\">Use 'Edit Skills' to add buffs to this scheme</font><br>");
			return this;
		}
		
		// Configuração de paginação
		int skillsPerPage = 10;
		int maxPage = (int) Math.ceil((double) skills.size() / skillsPerPage);
		page = Math.max(1, Math.min(page, maxPage));
		
		int start = (page - 1) * skillsPerPage;
		int end = Math.min(start + skillsPerPage, skills.size());
		
		sb.append("<font color=\"LEVEL\">Skills in this scheme:</font><br>");
		
		// Navegação de páginas (topo)
		if (maxPage > 1)
		{
			addPaginationControls(schemeName, page, maxPage, "managescheme");
			sb.append("<br>");
		}
		
		sb.append("<table width=500>");
		
		int count = 0;
		for (int i = start; i < end; i++)
		{
			int skillId = skills.get(i);
			String card = skillCardCreator.apply(skillId);
			
			if (!card.isEmpty())
			{
				if ((count % 2) == 0)
				{
					sb.append("<tr>");
				}
				sb.append("<td width=250 align=center valign=top>").append(card).append("</td>");
				if (((count % 2) == 1) || (i == (end - 1)))
				{
					sb.append("</tr>");
				}
				count++;
			}
		}
		
		sb.append("</table>");
		
		// Navegação de páginas (rodapé)
		if (maxPage > 1)
		{
			sb.append("<br>");
			addPaginationControls(schemeName, page, maxPage, "managescheme");
		}
		
		return this;
	}
	
	public HtmlBuilder addTypesNavigation(List<String> types, String currentType, String schemeName)
	{
		sb.append("<table width=700 style=\"table-layout: fixed;\">");
		
		int cellsPerRow = 7;
		int count = 0;
		
		for (String type : types)
		{
			if ((count % cellsPerRow) == 0)
			{
				sb.append("<tr>");
			}
			
			sb.append("<td width=").append(100 / cellsPerRow).append("% align=center style=\"padding: 2px;\">");
			
			if (type.equals(currentType))
			{
				sb.append("<font color=\"LEVEL\">").append(escapeHtml(type)).append("</font>");
			}
			else
			{
				addButton(type, "_bbsbuffcustom;editscheme;" + type + ";" + schemeName + ";1", 85, 20);
			}
			
			sb.append("</td>");
			count++;
			
			if (((count % cellsPerRow) == 0) || (count == types.size()))
			{
				sb.append("</tr>");
			}
		}
		
		// Preencher células vazias para manter alinhamento
		if ((count % cellsPerRow) != 0)
		{
			int emptyCells = cellsPerRow - (count % cellsPerRow);
			for (int i = 0; i < emptyCells; i++)
			{
				sb.append("<td></td>");
			}
			sb.append("</tr>");
		}
		
		sb.append("</table><br>");
		return this;
	}
	
	public HtmlBuilder addEditableBuffsGrid(List<Integer> buffIds, String schemeName, String currentCategory, int currentPage, Function<Integer, String> buffCardCreator)
	{
		if (buffIds.isEmpty())
		{
			sb.append("<font color=\"AAAAAA\">No buffs available in this category</font>");
			return this;
		}
		
		// Configuração de paginação - 6 buffs por página (3 linhas × 2 colunas)
		int buffsPerPage = 10;
		int maxPage = (int) Math.ceil((double) buffIds.size() / buffsPerPage);
		currentPage = Math.max(1, Math.min(currentPage, maxPage));
		
		int start = (currentPage - 1) * buffsPerPage;
		int end = Math.min(start + buffsPerPage, buffIds.size());
		
		// Mostrar indicador de página
		sb.append("<font color=\"LEVEL\">Page ").append(currentPage).append(" of ").append(maxPage).append("</font><br>");
		
		sb.append("<table width=650>");
		
		int count = 0;
		for (int i = start; i < end; i++)
		{
			int skillId = buffIds.get(i);
			String card = buffCardCreator.apply(skillId);
			
			if (!card.isEmpty())
			{
				if ((count % 2) == 0)
				{
					sb.append("<tr>");
				}
				sb.append("<td width=325 align=center valign=top>").append(card).append("</td>");
				if (((count % 2) == 1) || (i == (end - 1)))
				{
					sb.append("</tr>");
				}
				count++;
			}
		}
		
		sb.append("</table>");
		
		// Controles de paginação - MÉTODO IMPLEMENTADO AQUI MESMO
		if (maxPage > 1)
		{
			sb.append("<br><table width=400><tr>");
			
			// Botão Previous
			if (currentPage > 1)
			{
				sb.append("<td width=100 align=left>");
				addButton("Previous", "_bbsbuffcustom;editscheme;" + currentCategory + ";" + schemeName + ";" + (currentPage - 1), 80, 20);
				sb.append("</td>");
			}
			else
			{
				sb.append("<td width=100></td>");
			}
			
			// Indicador de página
			sb.append("<td width=200 align=center>");
			sb.append("<font color=\"LEVEL\">Page ").append(currentPage).append("/").append(maxPage).append("</font>");
			sb.append("</td>");
			
			// Botão Next
			if (currentPage < maxPage)
			{
				sb.append("<td width=100 align=right>");
				addButton("Next", "_bbsbuffcustom;editscheme;" + currentCategory + ";" + schemeName + ";" + (currentPage + 1), 80, 20);
				sb.append("</td>");
			}
			else
			{
				sb.append("<td width=100></td>");
			}
			
			sb.append("</tr></table>");
		}
		
		return this;
	}
	
	public HtmlBuilder addGroupSkillList(Player player, String groupType, String schemeName, int page, Function<Object[], String> skillCardCreator)
	{
		sb.append("<!-- Group skill list would be rendered here -->");
		return this;
	}
	
	public String createSkillCard(String icon, String name, int level, String action, String buttonText, int width)
	{
		return createSkillCard(icon, name, level, action, buttonText, width, "L2UI_CT1.Button_DF");
	}
	
	public String createSkillCard(String icon, String name, int level, String action, String buttonText, int width, String buttonStyle)
	{
		StringBuilder card = new StringBuilder();
		card.append("<table width=").append(width).append(" bgcolor=\"2B2B2B\" cellpadding=5 cellspacing=1>").append("<tr><td align=center>").append("<table width=100%><tr>").append("<td width=45 valign=middle>").append("<img src=\"").append(icon).append("\" width=32 height=32>").append("</td>").append("<td width=150 valign=middle>").append("<font color=\"FFFFFF\">").append(escapeHtml(name)).append("</font><br1>").append("<font color=\"B0B0B0\" size=\"-2\">Lv. ").append(level).append("</font>").append("</td>").append("<td width=70 valign=middle align=center>").append("<button value=\"").append(escapeHtml(buttonText)).append("\" action=\"bypass -h ").append(escapeHtml(action)).append("\" width=65 height=24 back=\"").append(buttonStyle).append("_Down\" fore=\"").append(buttonStyle).append("\">").append("</td></tr></table>").append("</td></tr></table>");
		return card.toString();
	}
	
	public String createBuffCard(String icon, String name, String action, int width)
	{
		StringBuilder card = new StringBuilder();
		card.append("<table width=").append(width).append(" bgcolor=\"2B2B2B\" cellpadding=3 cellspacing=0>").append("<tr><td align=center>").append("<table width=").append(width - 20).append("><tr>").append("<td width=40 valign=middle>").append("<img src=\"").append(icon).append("\" width=32 height=32>").append("</td>").append("<td width=").append(width - 60).append(" valign=middle>").append("<button value=\"").append(escapeHtml(name)).append("\" action=\"bypass -h ").append(escapeHtml(action)).append("\" width=").append(width - 70).append(" height=32 back=\"L2UI_CT1.Button_DF_Down\" fore=\"L2UI_CT1.Button_DF\">").append("</td></tr></table>").append("</td></tr></table>");
		return card.toString();
	}
	
	private void addPaginationControls(String schemeName, int currentPage, int maxPage, String command)
	{
		sb.append("<table width=300><tr>");
		
		// Botão Previous
		if (currentPage > 1)
		{
			sb.append("<td width=100 align=left>");
			addButton("Previous", "_bbsbuffcustom;" + command + ";" + schemeName + ";" + (currentPage - 1), 80, 20);
			sb.append("</td>");
		}
		else
		{
			sb.append("<td width=100></td>");
		}
		
		// Indicador de página
		sb.append("<td width=100 align=center>");
		sb.append("<font color=\"LEVEL\">Page ").append(currentPage).append("/").append(maxPage).append("</font>");
		sb.append("</td>");
		
		// Botão Next
		if (currentPage < maxPage)
		{
			sb.append("<td width=100 align=right>");
			addButton("Next", "_bbsbuffcustom;" + command + ";" + schemeName + ";" + (currentPage + 1), 80, 20);
			sb.append("</td>");
		}
		else
		{
			sb.append("<td width=100></td>");
		}
		
		sb.append("</tr></table>");
	}
	
	public String build()
	{
		sb.append("</center></body></html>");
		return sb.toString();
	}
	
	public HtmlBuilder append(String content)
	{
		sb.append(content);
		return this;
	}
	
	private String escapeHtml(String input)
	{
		if (input == null)
		{
			return "";
		}
		
		// Substituição manual para evitar problemas com apostrofos
		// NÃO converter apostrofos ('') para evitar corrupção de nomes como "Pa'agrio"
		return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}