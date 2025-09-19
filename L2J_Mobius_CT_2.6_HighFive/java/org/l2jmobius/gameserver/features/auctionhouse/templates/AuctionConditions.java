package org.l2jmobius.gameserver.features.auctionhouse.templates;

import java.util.ArrayList;
import java.util.List;

import org.l2jmobius.gameserver.model.item.EtcItem;
import org.l2jmobius.gameserver.model.item.Weapon;
import org.l2jmobius.gameserver.model.item.instance.Item;
import org.l2jmobius.gameserver.model.item.type.ArmorType;
import org.l2jmobius.gameserver.model.item.type.EtcItemType;
import org.l2jmobius.gameserver.model.item.type.WeaponType;
import org.l2jmobius.gameserver.model.skill.holders.SkillHolder;

/**
 * Defines a list of conditions used to filter items into auction categories. Ported from L2JSunrise and adapted for L2JMobius.
 * @author GodFather
 */
public class AuctionConditions
{
	// NOTAS DE ADAPTAÇÃO:
	// - Todos os imports e tipos de classes foram atualizados para o padrão L2JMobius.
	// - L2ItemInstance -> Item
	// - L2EtcItem -> EtcItem, L2Weapon -> Weapon
	// - item.getItem() -> item.getTemplate() para acessar a ItemTemplate.
	
	public static abstract class AuctionCondition
	{
		public abstract boolean checkCondition(Item item, AuctionHouse entrance);
	}
	
	public static class AuctionConditionEtcType extends AuctionCondition
	{
		private final List<EtcItemType> _types = new ArrayList<>();
		
		public AuctionConditionEtcType(EtcItemType... types)
		{
			for (EtcItemType type : types)
			{
				_types.add(type);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			if (!(item.getTemplate() instanceof EtcItem))
			{
				return false;
			}
			return _types.contains(item.getTemplate().getItemType());
		}
	}
	
	public static class AuctionConditionWeaponType extends AuctionCondition
	{
		private final boolean _isMagicWeapon;
		private final List<WeaponType> _types = new ArrayList<>();
		
		public AuctionConditionWeaponType(boolean isMagicWeapon, WeaponType... types)
		{
			_isMagicWeapon = isMagicWeapon;
			for (WeaponType type : types)
			{
				_types.add(type);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			if (!item.isWeapon())
			{
				return false;
			}
			if (_isMagicWeapon != ((Weapon) item.getTemplate()).isMagicWeapon())
			{
				return false;
			}
			return _types.contains(item.getTemplate().getItemType());
		}
	}
	
	public static class AuctionConditionArmorType extends AuctionCondition
	{
		private final List<ArmorType> _types = new ArrayList<>();
		
		public AuctionConditionArmorType(ArmorType... types)
		{
			for (ArmorType type : types)
			{
				_types.add(type);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			if (!item.isArmor())
			{
				return false;
			}
			return _types.contains(item.getTemplate().getItemType());
		}
	}
	
	public static class AuctionConditionSkill extends AuctionCondition
	{
		private final List<Integer> _skills = new ArrayList<>();
		
		public AuctionConditionSkill(int... skills)
		{
			for (int skill : skills)
			{
				_skills.add(skill);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			if (item.getTemplate().getSkills() == null)
			{
				return false;
			}
			for (SkillHolder skill : item.getTemplate().getSkills())
			{
				if (_skills.contains(skill.getSkillId()))
				{
					return true;
				}
			}
			return false;
		}
	}
	
	public static class AuctionConditionSlot extends AuctionCondition
	{
		private final List<Long> _slots = new ArrayList<>();
		
		public AuctionConditionSlot(long... slots)
		{
			for (long slot : slots)
			{
				_slots.add(slot);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			return _slots.stream().anyMatch(s -> (item.getTemplate().getBodyPart() & s) == s);
		}
	}
	
	public static class AuctionConditionIcon extends AuctionCondition
	{
		private final List<String> _icons = new ArrayList<>();
		
		public AuctionConditionIcon(String... icons)
		{
			for (String icon : icons)
			{
				_icons.add(icon);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			if (item.getTemplate().getIcon() == null)
			{
				return false;
			}
			for (String icon : _icons)
			{
				if (item.getTemplate().getIcon().startsWith(icon))
				{
					return true;
				}
			}
			return false;
		}
	}
	
	public static class AuctionConditionName extends AuctionCondition
	{
		private final List<String> _names = new ArrayList<>();
		
		public AuctionConditionName(String... names)
		{
			for (String name : names)
			{
				_names.add(name);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			for (String name : _names)
			{
				if (item.getTemplate().getName().startsWith(name))
				{
					return true;
				}
			}
			return false;
		}
	}
	
	public static class AuctionConditionHandler extends AuctionCondition
	{
		private final List<String> _handlers = new ArrayList<>();
		
		public AuctionConditionHandler(String... handlers)
		{
			for (String handler : handlers)
			{
				_handlers.add(handler);
			}
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			if (!(item.getTemplate() instanceof EtcItem))
			{
				return false;
			}
			if (((EtcItem) item.getTemplate()).getHandlerName() == null)
			{
				return false;
			}
			for (String handler : _handlers)
			{
				if (((EtcItem) item.getTemplate()).getHandlerName().equalsIgnoreCase(handler))
				{
					return true;
				}
			}
			return false;
		}
	}
	
	public static class AuctionConditionForPet extends AuctionCondition
	{
		private final boolean _isForPet;
		
		public AuctionConditionForPet(boolean isForPet)
		{
			_isForPet = isForPet;
		}
		
		@Override
		public boolean checkCondition(Item item, AuctionHouse entrance)
		{
			return _isForPet == item.getTemplate().isPetItem();
		}
	}
}