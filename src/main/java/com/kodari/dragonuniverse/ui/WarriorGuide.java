package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;
import java.util.List;

/** A vanilla written book, usable without a resource pack or completed character. */
public final class WarriorGuide {
    private final NamespacedKey key;
    public WarriorGuide(DragonUniversePlugin plugin) {
        key = new NamespacedKey(plugin, "warrior_guide");
    }

    record Chapter(String heading, String body) {}
    static final List<Chapter> CHAPTERS = List.of(
        new Chapter("YOUR JOURNEY", "Welcome, warrior!\n\n1. Create a character.\n2. Train and level up.\n3. Learn Ki techniques.\n4. Master your forms.\n5. Explore and compete.\n\n/du opens your menus.\n/tutorial reopens this guide."),
        new Chapter("CREATE A CHARACTER", "Use /createcharacter. Select your race, confirm it, then use:\n/name Your Name\n\nYour race is permanent. A random boon and flaw are assigned once. There are no rerolls."),
        new Chapter("CHOOSE YOUR RACE", "Saiyan: low-health melee.\nHuman: mastery.\nNamekian: regeneration.\nMajin: damage resistance.\nAndroid: infinite Ki.\nFrieza: lower Ki costs.\n\nReview the race cards before confirming."),
        new Chapter("LEVEL & ATTRIBUTES", "Fight hostile mobs and complete training or campaign objectives for XP.\n\nUse /stats to spend points on your attributes.\n/progression shows your next goals. /mastery tracks your forms."),
        new Chapter("KI & MOVEMENT", "Ki powers attacks and flight. Stamina fuels movement and defense.\n/ki charge toggles charging.\n/kifly toggles Ki flight.\n/dash and /vanish move you quickly.\nAndroids need no Ki charge."),
        new Chapter("LEARN KI ATTACKS", "Open /techniques and select Ki Blast first. Right-click its focus to cast. Some attacks require charging and another click to release.\n/cancelcharge aborts.\nTrain to unlock stronger attacks."),
        new Chapter("DEFEND & CLASH", "Sneak facing an attacker to guard; time it for a perfect guard.\n/clash boosts beam struggles.\n/aerial launch, pursue, then slam and hit an airborne target. Slam costs 20 stamina; both must be airborne."),
        new Chapter("TRAIN YOUR POWER", "Defeat 5 hostile mobs, then /training claim for XP and training points. Visit a martial arts master to learn techniques.\n/specialtrain lists trials. Some require gear or a gravity room."),
        new Chapter("RACIAL ADVANCEMENT", "Open /racial. Earn three permanent ranks with levels, training points and racial trials. Saiyans need Zenkai; Humans need base mastery. Other races use specialized training. Rank 2 unlocks /racial skill in base form. Bonuses pause during fusion."),
        new Chapter("TRANSFORMATIONS", "Use /transform to see unlock requirements and select a form. Train through hostile combat.\n\nSaiyans progress from SSJ to SSJ2 and SSJ3. Other races have their own forms. /transform base ends a form."),
        new Chapter("ADVANCED RACIAL FORMS", "Master your first racial form, earn racial ranks and gain levels. Humans unlock Beast, Namekians Orange, Majins Pure Majin, Androids Super Android, and Frieza race Golden then Black. See /transform for requirements."),
        new Chapter("SAIYAN PATHS", "At 100% SSJ3 mastery choose SSJ4 OR Super Saiyan God and later Blue. The choice is permanent.\n\n/transform opens the form menu. Review the confirmation before choosing."),
        new Chapter("ASSIMILATION & ABSORPTION", "Namekians visit a martial arts master to assimilate mentor legacies after meditation. Majins absorb echoes from completed campaign bosses. Open /racial legacy. Three permanent steps each, no player sacrifices. Requires base form."),
        new Chapter("SAIYAN SPECIAL FORMS", "Great Ape requires rank 2, level 12, 60% base mastery, open space and a full-moon night. Legendary Super Saiyan and Ultra Ego require rank 3 and mastered SSJ2 or SSJ3. Neither changes your permanent path."),
        new Chapter("KAIOKEN & INSTINCT", "Kaioken is independent and can stack with compatible forms. It strains your body. /kaioken list shows tiers.\n\nUltra Instinct Sign and full Ultra Instinct are independent and cannot stack. Train perfect guards in unboosted base."),
        new Chapter("STORY & BOSSES", "Use /campaign to check the current chapter, level and enemy objectives. /campaign fight starts its boss once ready.\n\nUse /campaign abandon if you need to leave the encounter."),
        new Chapter("DRAGON BALLS", "Hostile mobs can drop Dragon Balls. Collect all seven different stars.\n/dragonball checks missing stars.\n/dragonball wish potential, restore or training grants the corresponding wish."),
        new Chapter("FUSION", "Stand close to a partner in base form. Use /du > Fusion to invite them. Both must consent. Dance and Potara share a body; roles are randomized. Potara requires earrings. /fusion leave ends fusion."),
        new Chapter("WORLD & EQUIPMENT", "/planet lists configured destinations. Travel needs level 5 and base form.\n/tournament status checks sparring.\n/equipment lists recipes for useful gear, including Senzu and Dragon Radar."),
        new Chapter("LIVES & PERMANENT DEATH", "Normal mode has unlimited lives. Staff may enable PD: one life, Survival deaths and disconnects count. Red boss bar means PD is active. PD wipes your character and items automatically on respawn. Staff can void your latest unfair death even after a new character or logout. Surnames roll once per character."),
        new Chapter("YOUR ITEMS", "Ability focuses and this guide cannot be dropped. Gear and consumables can be traded and survive death. Dragon Balls drop on death unless the server keeps inventory. Normal items follow server rules. PD wipes override retention."),
        new Chapter("NEED HELP?", "Use /du for menus and /tutorial to read this guide any time. Install the matching resource pack for models and HUD visuals. Ask staff about planet, arena and training locations. Enjoy the journey!")
    );

    public ItemStack book() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.title(Component.text("Warrior's Guide"));
        meta.author(Component.text("DragonUniverse"));
        meta.pages(CHAPTERS.stream().map(c -> (Component) Component.text(c.heading(), NamedTextColor.DARK_RED)
                .append(Component.text("\n\n" + c.body(), NamedTextColor.BLACK))).toList());
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 10);
        book.setItemMeta(meta);
        return book;
    }

    boolean isGuide(ItemStack item) {
        return item != null && item.getType() == Material.WRITTEN_BOOK && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    /** Do not overwrite any slot or drop a guide when the inventory is full. */
    public void ensure(Player player) {
        boolean found=false;
        var inventory=player.getInventory();
        for(int slot=0;slot<inventory.getSize();slot++){
            ItemStack item=inventory.getItem(slot);
            if(!isGuide(item))continue;
            found=true;
            Byte version=item.getItemMeta().getPersistentDataContainer().get(key,PersistentDataType.BYTE);
            if(version==null||version<10){ItemStack updated=book();updated.setAmount(item.getAmount());inventory.setItem(slot,updated);}
        }
        if(found)return;
        if (player.getInventory().firstEmpty() < 0) {
            player.sendMessage("Your inventory is full. Use /tutorial to read the Warrior's Guide.");
            return;
        }
        if (player.getInventory().addItem(book()).isEmpty()) {
            player.sendMessage("Your Warrior's Guide is ready! Right-click it or use /tutorial.");
        }
    }

    public void open(Player player) { player.openBook(book()); }
}
