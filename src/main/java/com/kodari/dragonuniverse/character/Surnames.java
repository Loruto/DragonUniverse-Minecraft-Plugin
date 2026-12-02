package com.kodari.dragonuniverse.character;
import java.util.List;
import java.util.Random;

/** One weighted surname per character; rarity is cosmetic, never a paid reroll. */
public final class Surnames {
    private Surnames(){}
    public enum Rarity { COMMON, RARE, EPIC, LEGENDARY }
    public static Rarity rarity(int roll){
        if(roll<0||roll>=10000)throw new IllegalArgumentException("Invalid roll");
        return roll<7000?Rarity.COMMON:roll<9200?Rarity.RARE:roll<9900?Rarity.EPIC:Rarity.LEGENDARY;
    }
    public static List<String> pool(Profile.Race race,Rarity rarity){
        return switch(race){
            case SAIYAN -> switch(rarity){case COMMON->List.of("Renso","Taro","Kabu","Ruka","Sora");case RARE->List.of("Bardock","Turles","Paragus");case EPIC->List.of("Son","Cumber");case LEGENDARY->List.of("Vegeta","Broly");};
            case HUMAN -> switch(rarity){case COMMON->List.of("Kato","Mori","Akiyama","Hayashi","Sato");case RARE->List.of("Satan","Roshi","Yamcha");case EPIC->List.of("Brief","Shin");case LEGENDARY->List.of("Tenshin","Kamesen");};
            case NAMEKIAN -> switch(rarity){case COMMON->List.of("Muri","Dende","Kargo","Nema");case RARE->List.of("Nail","Moori","Tsuno");case EPIC->List.of("Kami","Guru");case LEGENDARY->List.of("Piccolo","Katas");};
            case MAJIN -> switch(rarity){case COMMON->List.of("Momo","Puff","Gumi","Nubi");case RARE->List.of("Bibidi","Babidi","Maju");case EPIC->List.of("Buu","Dabura");case LEGENDARY->List.of("Kid","Uub");};
            case ANDROID -> switch(rarity){case COMMON->List.of("Unit","Cipher","Vector","Circuit");case RARE->List.of("Gamma","Drift","Sigma");case EPIC->List.of("Gero","Hedo");case LEGENDARY->List.of("Cell","Omega");};
            case FRIEZA -> switch(rarity){case COMMON->List.of("Frost","Chill","Glace","Rime");case RARE->List.of("Chilled","Glacier","Ice");case EPIC->List.of("Cooler","Cold");case LEGENDARY->List.of("Frieza","Arcos");};
        };
    }
    public static boolean ensure(Profile p,Random random){
        if(p.race==null||p.characterName.isBlank()||p.trait.isBlank()||!p.surname.isBlank())return false;
        Rarity rarity=rarity(random.nextInt(10000));var names=pool(p.race,rarity);
        p.surname=names.get(random.nextInt(names.size()));p.surnameRarity=rarity.name();return true;
    }
}
