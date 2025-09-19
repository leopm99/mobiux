package org.l2jmobius.commons.util;

/**
 * Classe utilitária para escape e unescape de strings HTML. Equivalente à org.apache.commons.text.StringEscapeUtils
 */
public final class StringEscapeUtils
{
	private StringEscapeUtils()
	{
		// Classe utilitária - não deve ser instanciada
	}
	
	/**
	 * Escapa caracteres especiais em uma string para uso seguro em HTML (HTML4). Equivalente a escapeHtml4()
	 * @param input
	 * @return
	 */
	public static String escapeHtml4(String input)
	{
		return escapeHtml(input);
	}
	
	/**
	 * Reverte o escape HTML4, convertendo entidades de volta para caracteres. Equivalente a unescapeHtml4()
	 * @param input
	 * @return
	 */
	public static String unescapeHtml4(String input)
	{
		return unescapeHtml(input);
	}
	
	/**
	 * Escapa caracteres especiais em uma string para uso seguro em HTML.
	 * @param input
	 * @return
	 */
	public static String escapeHtml(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		StringBuilder sb = new StringBuilder(input.length() * 2);
		
		for (int i = 0; i < input.length(); i++)
		{
			char c = input.charAt(i);
			
			switch (c)
			{
				case '&':
					sb.append("&amp;");
					break;
				case '<':
					sb.append("&lt;");
					break;
				case '>':
					sb.append("&gt;");
					break;
				case '"':
					sb.append("&quot;");
					break;
				case '\'':
					sb.append("&#39;");
					break;
				case '/':
					sb.append("&#47;");
					break;
				default:
					// Caracteres Unicode e outros caracteres especiais
					if ((c > 127) || Character.isISOControl(c))
					{
						sb.append("&#").append((int) c).append(";");
					}
					else
					{
						sb.append(c);
					}
					break;
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Reverte o escape HTML, convertendo entidades de volta para caracteres.
	 * @param input
	 * @return
	 */
	public static String unescapeHtml(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		StringBuilder sb = new StringBuilder(input.length());
		int length = input.length();
		int i = 0;
		
		while (i < length)
		{
			char c = input.charAt(i);
			
			if (c == '&')
			{
				int semicolonIndex = input.indexOf(';', i + 1);
				
				if (semicolonIndex != -1)
				{
					String entity = input.substring(i + 1, semicolonIndex);
					
					switch (entity)
					{
						case "amp":
							sb.append('&');
							i = semicolonIndex + 1;
							break;
						case "lt":
							sb.append('<');
							i = semicolonIndex + 1;
							break;
						case "gt":
							sb.append('>');
							i = semicolonIndex + 1;
							break;
						case "quot":
							sb.append('"');
							i = semicolonIndex + 1;
							break;
						case "apos":
							sb.append('\'');
							i = semicolonIndex + 1;
							break;
						case "#39":
							sb.append('\'');
							i = semicolonIndex + 1;
							break;
						case "#47":
							sb.append('/');
							i = semicolonIndex + 1;
							break;
						default:
							// Entidades numéricas (&#123;)
							if (entity.startsWith("#"))
							{
								try
								{
									String numberStr = entity.substring(1);
									int charCode;
									
									if (numberStr.startsWith("x") || numberStr.startsWith("X"))
									{
										// Hexadecimal
										charCode = Integer.parseInt(numberStr.substring(1), 16);
									}
									else
									{
										// Decimal
										charCode = Integer.parseInt(numberStr);
									}
									
									sb.append((char) charCode);
									i = semicolonIndex + 1;
								}
								catch (NumberFormatException e)
								{
									// Não é uma entidade numérica válida, tratar como texto normal
									sb.append(c);
									i++;
								}
							}
							else
							{
								// Entidade desconhecida, tratar como texto normal
								sb.append(c);
								i++;
							}
							break;
					}
				}
				else
				{
					// '&' sem ';', tratar como texto normal
					sb.append(c);
					i++;
				}
			}
			else
			{
				sb.append(c);
				i++;
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Escapa caracteres especiais em JavaScript/JSON. Equivalente a escapeEcmaScript()
	 * @param input
	 * @return
	 */
	public static String escapeJavaScript(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		StringBuilder sb = new StringBuilder(input.length() * 2);
		
		for (int i = 0; i < input.length(); i++)
		{
			char c = input.charAt(i);
			
			switch (c)
			{
				case '"':
					sb.append("\\\"");
					break;
				case '\'':
					sb.append("\\'");
					break;
				case '\\':
					sb.append("\\\\");
					break;
				case '\b':
					sb.append("\\b");
					break;
				case '\f':
					sb.append("\\f");
					break;
				case '\n':
					sb.append("\\n");
					break;
				case '\r':
					sb.append("\\r");
					break;
				case '\t':
					sb.append("\\t");
					break;
				default:
					// Caracteres Unicode
					if ((c < 32) || (c > 127))
					{
						sb.append("\\u").append(String.format("%04x", (int) c));
					}
					else
					{
						sb.append(c);
					}
					break;
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Reverte o escape JavaScript/JSON. Equivalente a unescapeEcmaScript()
	 * @param input
	 * @return
	 */
	public static String unescapeJavaScript(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		StringBuilder sb = new StringBuilder(input.length());
		int length = input.length();
		int i = 0;
		
		while (i < length)
		{
			char c = input.charAt(i);
			
			if ((c == '\\') && ((i + 1) < length))
			{
				char nextChar = input.charAt(i + 1);
				
				switch (nextChar)
				{
					case '"':
						sb.append('"');
						i += 2;
						break;
					case '\'':
						sb.append('\'');
						i += 2;
						break;
					case '\\':
						sb.append('\\');
						i += 2;
						break;
					case 'b':
						sb.append('\b');
						i += 2;
						break;
					case 'f':
						sb.append('\f');
						i += 2;
						break;
					case 'n':
						sb.append('\n');
						i += 2;
						break;
					case 'r':
						sb.append('\r');
						i += 2;
						break;
					case 't':
						sb.append('\t');
						i += 2;
						break;
					case 'u':
						// Unicode escape sequence uXXXX
						if ((i + 5) < length)
						{
							try
							{
								String hex = input.substring(i + 2, i + 6);
								int charCode = Integer.parseInt(hex, 16);
								sb.append((char) charCode);
								i += 6;
							}
							catch (NumberFormatException e)
							{
								// Sequência unicode inválida, tratar como texto normal
								sb.append(c);
								i++;
							}
						}
						else
						{
							sb.append(c);
							i++;
						}
						break;
					default:
						// Escape sequence desconhecida, tratar como texto normal
						sb.append(c);
						i++;
						break;
				}
			}
			else
			{
				sb.append(c);
				i++;
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Escapa caracteres especiais em XML. Equivalente a escapeXml11()
	 * @param input
	 * @return
	 */
	public static String escapeXml(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		StringBuilder sb = new StringBuilder(input.length() * 2);
		
		for (int i = 0; i < input.length(); i++)
		{
			char c = input.charAt(i);
			
			switch (c)
			{
				case '&':
					sb.append("&amp;");
					break;
				case '<':
					sb.append("&lt;");
					break;
				case '>':
					sb.append("&gt;");
					break;
				case '"':
					sb.append("&quot;");
					break;
				case '\'':
					sb.append("&apos;");
					break;
				default:
					// Caracteres de controle (exceto tab, LF, CR)
					if (Character.isISOControl(c) && (c != '\t') && (c != '\n') && (c != '\r'))
					{
						// Ignorar caracteres de controle não permitidos em XML
						continue;
					}
					else if (c > 127)
					{
						// Caracteres Unicode
						sb.append("&#").append((int) c).append(";");
					}
					else
					{
						sb.append(c);
					}
					break;
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Reverte o escape XML. Equivalente a unescapeXml()
	 * @param input
	 * @return
	 */
	public static String unescapeXml(String input)
	{
		// O unescape XML é similar ao unescape HTML
		return unescapeHtml(input);
	}
	
	/**
	 * Escapa caracteres especiais em CSV. Equivalente a escapeCsv()
	 * @param input
	 * @return
	 */
	public static String escapeCsv(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		// CSV requer escape se contiver vírgula, quebra de linha ou aspas
		if (input.contains(",") || input.contains("\"") || input.contains("\n") || input.contains("\r"))
		{
			// Substituir " por ""
			String escaped = input.replace("\"", "\"\"");
			return "\"" + escaped + "\"";
		}
		
		return input;
	}
	
	/**
	 * Reverte o escape CSV. Equivalente a unescapeCsv()
	 * @param input
	 * @return
	 */
	public static String unescapeCsv(String input)
	{
		if (input == null)
		{
			return null;
		}
		
		// Se não está entre aspas, retornar como está
		if (!input.startsWith("\"") || !input.endsWith("\""))
		{
			return input;
		}
		
		// Remover aspas externas e substituir "" por "
		String unescaped = input.substring(1, input.length() - 1);
		return unescaped.replace("\"\"", "\"");
	}
	
	/**
	 * Método auxiliar para verificar se uma string precisa de escape HTML
	 * @param input
	 * @return
	 */
	public static boolean needsHtmlEscape(String input)
	{
		if (input == null)
		{
			return false;
		}
		
		for (int i = 0; i < input.length(); i++)
		{
			char c = input.charAt(i);
			if ((c == '&') || (c == '<') || (c == '>') || (c == '"') || (c == '\'') || (c == '/') || (c > 127) || Character.isISOControl(c))
			{
				return true;
			}
		}
		
		return false;
	}
	
	/**
	 * Método auxiliar para verificar se uma string contém entidades HTML escapadas
	 * @param input
	 * @return
	 */
	public static boolean containsHtmlEntities(String input)
	{
		if (input == null)
		{
			return false;
		}
		
		return input.contains("&amp;") || input.contains("&lt;") || input.contains("&gt;") || input.contains("&quot;") || input.contains("&#39;") || input.contains("&#47;") || input.matches("&#\\d+;") || input.matches("&#x[0-9a-fA-F]+;");
	}
}