package org.l2jmobius.gameserver.features.auctionhouse.templates;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.l2jmobius.gameserver.features.auctionhouse.model.AuctionHouseEntrance;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionCondition;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionArmorType;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionEtcType;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionForPet;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionHandler;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionIcon;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionName;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionSkill;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionSlot;
import org.l2jmobius.gameserver.features.auctionhouse.templates.AuctionConditions.AuctionConditionWeaponType;
import org.l2jmobius.gameserver.model.item.ItemTemplate;
import org.l2jmobius.gameserver.model.item.instance.Item;
import org.l2jmobius.gameserver.model.item.type.ArmorType;
import org.l2jmobius.gameserver.model.item.type.EtcItemType;
import org.l2jmobius.gameserver.model.item.type.WeaponType;

/**
 * Defines the list of available categories for the Auction House. Ported from L2JSunrise and adapted for L2JMobius.
 * @author GodFather
 */
public enum AuctionHouse
{
	
	// Structure: Name, Category, Conditions
	ITEM_PET_WEAPON("Pet Weapon", "Pet Goods", new AuctionConditionSlot(ItemTemplate.SLOT_R_HAND), new AuctionConditionForPet(true)),
	ITEM_PET_ARMOR("Pet Armor", "Pet Goods", new AuctionConditionSlot(ItemTemplate.SLOT_CHEST), new AuctionConditionForPet(true)),
	ITEM_PET_JEWEL("Pet Jewel", "Pet Goods", new AuctionConditionSlot(ItemTemplate.SLOT_NECK), new AuctionConditionForPet(true)),
	ITEM_PET_COLLAR("Pet Collar", "Pet Goods", new AuctionConditionEtcType(EtcItemType.PET_COLLAR)),
	ITEM_PET_SUPPLIES("Pet Supplies", "Pet Goods", new AuctionConditionForPet(true)),
	
	ITEM_WEAPON_ONE_HANDED_SWORD("1-H Sword", "Weapon", new AuctionConditionWeaponType(false, WeaponType.SWORD)),
	ITEM_WEAPON_ONE_HANDED_MAGIC_SWORD("1-H Magic Sword", "Weapon", new AuctionConditionWeaponType(true, WeaponType.SWORD)),
	ITEM_WEAPON_DAGGER("Dagger", "Weapon", new AuctionConditionWeaponType(false, WeaponType.DAGGER)),
	ITEM_WEAPON_RAPIER("Rapier", "Weapon", new AuctionConditionWeaponType(false, WeaponType.RAPIER)),
	ITEM_WEAPON_ANCIENT_SWORD("Ancient Sword", "Weapon", new AuctionConditionWeaponType(false, WeaponType.ANCIENTSWORD)),
	ITEM_WEAPON_DUAL_SWORD("Dual Sword", "Weapon", new AuctionConditionWeaponType(false, WeaponType.DUAL)),
	ITEM_WEAPON_DUAL_DAGGER("Dual Dagger", "Weapon", new AuctionConditionWeaponType(false, WeaponType.DUALDAGGER)),
	ITEM_WEAPON_ONE_HANDED_BLUNT("Blunt", "Weapon", new AuctionConditionWeaponType(false, WeaponType.BLUNT)),
	ITEM_WEAPON_ONE_HANDED_MAGIC_BLUNT("Magic Blunt", "Weapon", new AuctionConditionWeaponType(true, WeaponType.BLUNT)),
	ITEM_WEAPON_BOW("Bow", "Weapon", new AuctionConditionWeaponType(false, WeaponType.BOW)),
	ITEM_WEAPON_CROSSBOW("Crossbow", "Weapon", new AuctionConditionWeaponType(false, WeaponType.CROSSBOW)),
	ITEM_WEAPON_POLE("Pole", "Weapon", new AuctionConditionWeaponType(false, WeaponType.POLE)),
	ITEM_WEAPON_FIST("Fists", "Weapon", new AuctionConditionWeaponType(false, WeaponType.DUALFIST)),
	ITEM_WEAPON_OTHER("Other", "Weapon", new AuctionConditionWeaponType(false, WeaponType.ETC)),
	
	ITEM_ARMOR_HELMET("Helmet", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_HEAD)),
	ITEM_ARMOR_UPPER_PIECE("Upper Piece", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_CHEST)),
	ITEM_ARMOR_LOWER_PIECE("Lower Piece", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_LEGS)),
	ITEM_ARMOR_FULL_BODY("Full Body", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_FULL_ARMOR)),
	ITEM_ARMOR_GLOVES("Gloves", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_GLOVES)),
	ITEM_ARMOR_BOOTS("Boots", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_FEET)),
	ITEM_ARMOR_SHIELD("Shield", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_L_HAND), new AuctionConditionArmorType(ArmorType.SHIELD)),
	ITEM_ARMOR_SIGIL("Sigil", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_L_HAND), new AuctionConditionArmorType(ArmorType.SIGIL)),
	ITEM_ARMOR_UNDERWEAR("Underwear", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_UNDERWEAR)),
	ITEM_ARMOR_CLOAK("Cloak", "Armor", new AuctionConditionSlot(ItemTemplate.SLOT_BACK)),
	
	ITEM_ACCESORY_RING("Ring", "Accesory", new AuctionConditionSlot(ItemTemplate.SLOT_L_FINGER, ItemTemplate.SLOT_R_FINGER)),
	ITEM_ACCESORY_EARRING("Earring", "Accesory", new AuctionConditionSlot(ItemTemplate.SLOT_L_EAR, ItemTemplate.SLOT_R_EAR)),
	ITEM_ACCESORY_NECKLACE("Necklace", "Accesory", new AuctionConditionSlot(ItemTemplate.SLOT_NECK)),
	ITEM_ACCESORY_BELT("Belt", "Accesory", new AuctionConditionSlot(ItemTemplate.SLOT_BELT)),
	ITEM_ACCESORY_BRACELET("Bracelet", "Accesory", new AuctionConditionSlot(ItemTemplate.SLOT_L_BRACELET, ItemTemplate.SLOT_R_BRACELET)),
	ITEM_ACCESORY_HAIR("Hair Accesory", "Accesory", new AuctionConditionSlot(ItemTemplate.SLOT_HAIR, ItemTemplate.SLOT_HAIR2, ItemTemplate.SLOT_HAIRALL)),
	
	ITEM_SUPPLY_POTION("Potion", "Supplies", new AuctionConditionEtcType(EtcItemType.POTION)),
	ITEM_SUPPLY_SCROLL_ENCHANT_WEAPON("Scroll: Enchant Weapon", "Supplies", new AuctionConditionEtcType(EtcItemType.SCRL_ENCHANT_WP, EtcItemType.BLESS_SCRL_ENCHANT_WP)),
	ITEM_SUPPLY_SCROLL_ENCHANT_ARMOR("Scroll: Enchant Armor", "Supplies", new AuctionConditionEtcType(EtcItemType.SCRL_ENCHANT_AM, EtcItemType.BLESS_SCRL_ENCHANT_AM)),
	ITEM_SUPPLY_SCROLL_OTHER("Scroll: Other", "Supplies", new AuctionConditionEtcType(EtcItemType.SCROLL)),
	ITEM_SUPPLY_SOULSHOT("Soulshot", "Supplies", new AuctionConditionHandler("Soulshots", "BeastSoulShot")),
	ITEM_SUPPLY_SPIRITSHOT("Spiritshot", "Supplies", new AuctionConditionHandler("Spiritshots", "BeastSpiritshot")),
	
	ITEM_ETC_ATTRIBUTE_STONE("Attribute Stone", "Etc", new AuctionConditionHandler("AttributeStones")),
	ITEM_ETC_LIFE_STONE("Life Stone", "Etc", new AuctionConditionIcon("icon.etc_mineral")),
	ITEM_ETC_SOUL_CRYSTAL("Soul Crystal", "Etc", new AuctionConditionSkill(2096)),
	ITEM_ETC_SPELLBOOK("Spellbook", "Etc", new AuctionConditionIcon("icon.etc_spell_books_element_")),
	ITEM_ETC_CRYSTAL("Crystal", "Etc", new AuctionConditionName("Crystal:")),
	ITEM_ETC_GEMSTONE("Gemstone", "Etc", new AuctionConditionEtcType(EtcItemType.MATERIAL), new AuctionConditionName("Gemstone")),
	ITEM_ETC_POUCH("Magic Pouch", "Etc", new AuctionConditionIcon("icon.pouch_")),
	ITEM_ETC_PIN("Magic Pin", "Etc", new AuctionConditionIcon("icon.icon.pin_")),
	ITEM_ETC_MAGIC_ORNAMENT("Magic Ornament", "Etc", new AuctionConditionIcon("icon.etc_belt_deco_")),
	ITEM_ETC_MAGIC_CLIP("Magic Rune Clip", "Etc", new AuctionConditionIcon("icon.etc_rune_clip_")),
	ITEM_ETC_DYE("Dyes", "Etc", new AuctionConditionEtcType(EtcItemType.DYE)),
	ITEM_ETC_RECIPE("Recipe", "Etc", new AuctionConditionEtcType(EtcItemType.RECIPE)),
	ITEM_ETC_CRAFTING_INGREDIENTS("Crafting Ingredients", "Etc", new AuctionConditionEtcType(EtcItemType.MATERIAL)),
	ITEM_ETC_OTHER("Other Items", "Etc");
	
	private final String _name;
	private final String _category;
	private final List<AuctionCondition> _conditions = new ArrayList<>();
	
	private AuctionHouse(String name, String category)
	{
		_name = name;
		_category = category;
	}
	
	private AuctionHouse(String name, String category, AuctionCondition... conditions)
	{
		_name = name;
		_category = category;
		
		for (AuctionCondition cond : conditions)
		{
			_conditions.add(cond);
		}
	}
	
	public int getTopId()
	{
		return ordinal();
	}
	
	public String getTopName()
	{
		return _name;
	}
	
	public String getCategory()
	{
		return _category;
	}
	
	public List<AuctionCondition> getConditions()
	{
		return _conditions;
	}
	
	public static void generateEntrances(Map<Integer, AuctionHouseEntrance> rankings)
	{
		for (AuctionHouse rank : values())
		{
			rankings.put(rank.getTopId(), new AuctionHouseEntrance(rank.getTopId(), rank.getTopName(), rank.getCategory()));
		}
	}
	
	public static AuctionHouse getEntranceFromItem(Item item)
	{
		boolean found;
		for (AuctionHouse rank : values())
		{
			if (rank.getConditions().isEmpty())
			{
				continue;
			}
			
			found = true;
			for (AuctionCondition cond : rank.getConditions())
			{
				if (!cond.checkCondition(item, rank))
				{
					found = false;
					break;
				}
			}
			
			if (found)
			{
				return rank;
			}
		}
		return ITEM_ETC_OTHER;
	}
}