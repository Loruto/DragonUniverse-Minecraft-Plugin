package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.character.RaceProgression;
import com.kodari.dragonuniverse.form.Forms;
import com.kodari.dragonuniverse.form.Kaioken;
import java.util.ArrayList;
import java.util.List;

/** Display-only projection of the existing progression rules. */
public final class ProgressionView {
    private ProgressionView() {}
    public enum State { ACTIVE, UNLOCKED, CHOICE, LOCKED, EXCLUDED }
    public record Node(String id, int slot) {}
    private static final List<Node> SAIYAN = List.of(
            new Node("super_saiyan", 11), new Node("super_saiyan_2", 12),
            new Node("super_saiyan_3", 13), new Node("super_saiyan_4", 23),
            new Node("super_saiyan_god", 32), new Node("super_saiyan_blue", 33),
            new Node("great_ape",19),new Node("legendary_super_saiyan",21),new Node("ultra_ego",25));

    public static List<Node> nodes(Profile p) {
        var result = new ArrayList<Node>();
        if (p.race == Profile.Race.SAIYAN) result.addAll(SAIYAN);
        else if (p.race != null) {
            String id = switch (p.race) {
                case HUMAN -> "potential_unleashed";
                case NAMEKIAN -> "namekian_awakening";
                case MAJIN -> "majin_awakening";
                case ANDROID -> "android_overdrive";
                case FRIEZA -> "final_form";
                case SAIYAN -> throw new IllegalStateException();
            };
            result.add(new Node(id, 13));
            String advanced=switch(p.race){case HUMAN->"beast";case NAMEKIAN->"orange_namekian";case MAJIN->"pure_majin";case ANDROID->"android_super";case FRIEZA->"golden_frieza";default->throw new IllegalStateException();};
            result.add(new Node(advanced,22));
            if(p.race==Profile.Race.FRIEZA)result.add(new Node("black_frieza",23));
        }
        result.add(new Node("ultra_instinct_sign",39));
        result.add(new Node("ultra_instinct", 40));
        // Preserve visibility of staff-granted and currently forced forms from other races.
        int[] extraSlots = {11,12,13,15,19,20,21,22,23,24,25,28,29,30,32,33,37,38,39,41,42,43};
        int next = 0;
        for (String id : new java.util.TreeSet<>(Forms.ALL.keySet())) {
            if (id.equals("kaioken") || result.stream().anyMatch(n -> n.id().equals(id))) continue;
            if (p.form.equals(id) || p.grantedForms.contains(id) || p.mastery.getOrDefault(id,0)>0)
            {
                while(next<extraSlots.length&&occupied(result,extraSlots[next]))next++;
                if(next<extraSlots.length)result.add(new Node(id, extraSlots[next++]));
            }
        }
        return List.copyOf(result);
    }

    private static boolean occupied(List<Node> nodes,int slot){return nodes.stream().anyMatch(n->n.slot()==slot);}
    public static State state(Profile p, String id) {
        if (p.form.equals(id)) return State.ACTIVE;
        var path = Forms.pathFor(id);
        if (path != Profile.SaiyanPath.NONE && p.saiyanPath != Profile.SaiyanPath.NONE && p.saiyanPath != path)
            return State.EXCLUDED;
        if (Forms.canChoose(p,id)) return State.CHOICE;
        return Forms.unlock(p,id) ? State.UNLOCKED : State.LOCKED;
    }
    public static String label(String id) {
        return switch (id) {
            case "base" -> "Base Form";
            case "super_saiyan" -> "Super Saiyan";
            case "super_saiyan_2" -> "Super Saiyan 2";
            case "super_saiyan_3" -> "Super Saiyan 3";
            case "super_saiyan_4" -> "Super Saiyan 4";
            case "super_saiyan_god" -> "Super Saiyan God";
            case "super_saiyan_blue" -> "Super Saiyan Blue";
            case "ultra_instinct" -> "Ultra Instinct";
            case "kaioken" -> "Kaioken";
            case "potential_unleashed" -> "Potential Unleashed";
            case "namekian_awakening" -> "Namekian Awakening";
            case "majin_awakening" -> "Majin Awakening";
            case "android_overdrive" -> "Android Overdrive";
            case "final_form" -> "Final Form";
            case "beast" -> "Beast";
            case "orange_namekian" -> "Orange Namekian";
            case "pure_majin" -> "Pure Majin";
            case "android_super" -> "Super Android";
            case "golden_frieza" -> "Golden Frieza";
            case "black_frieza" -> "Black Frieza";
            case "great_ape" -> "Great Ape";
            case "legendary_super_saiyan" -> "Legendary Super Saiyan";
            case "ultra_ego" -> "Ultra Ego";
            case "ultra_instinct_sign" -> "Ultra Instinct Sign";
            default -> id;
        };
    }
    public static String bar(int value, int target) {
        int safeTarget = Math.max(1,target);
        int safeValue = Math.max(0,Math.min(safeTarget,value));
        int filled = (int)((long)safeValue*10/safeTarget);
        return "§a" + "|".repeat(filled) + "§7" + "|".repeat(10-filled) + " §f" + safeValue + "/" + safeTarget;
    }
    public static List<String> requirements(Profile p, String id) {
        var f = Forms.ALL.get(id);
        if (f == null) return List.of("Unknown form");
        var lines = new ArrayList<String>();
        lines.add("Requires: "+label(f.previous())+" mastery");
        lines.add(bar(p.mastery.getOrDefault(f.previous(),0),f.mastery()));
        if (f.race()!=null) lines.add("Race: "+f.race());
        if (Forms.instinct(id)) {
            lines.add("Level: "+p.level()+"/"+(id.equals("ultra_instinct")?20:12));
            lines.add("Perfect guards in unboosted base:");
            lines.add(bar(p.mastery.getOrDefault("instinct",0),id.equals("ultra_instinct")?30:15));
            lines.add("Cannot stack with Kaioken.");
            if(id.equals("ultra_instinct")){lines.add("Avoid all attacks from weaker/equal fighters and ordinary mobs.");lines.add("Stronger foes can penetrate your evasion.");lines.add("Environmental damage still applies.");}
            else lines.add("Imperfect evasion; consumes Ki and stamina.");
        }
        var advanced=Forms.ADVANCED.get(id);
        if(advanced!=null){lines.add("Racial rank: "+RaceProgression.rank(p)+"/"+advanced.rank());lines.add("Level: "+p.level()+"/"+advanced.level());lines.add("Prior form: "+(f.previous().equals("base")||Forms.unlock(p,f.previous())?"unlocked":"locked"));}
        if(id.equals("great_ape"))lines.add("Full-moon night in Overworld; open space required.");
        if(id.equals("ultra_ego"))lines.add("Receives 10% more combat damage.");
        var path=Forms.pathFor(id);
        if(path!=Profile.SaiyanPath.NONE) lines.add("Path: "+path+" | Yours: "+p.saiyanPath);
        if(p.grantedForms.contains(id)) lines.add("Staff-granted unlock (path rules still apply).");
        return List.copyOf(lines);
    }
    public static String kaiokenStatus(Profile p,int tier) {
        if (p.kaioken==tier) return "ACTIVE";
        if (!Kaioken.unlocked(p,tier)) return "LOCKED";
        if (!Kaioken.compatible(p.form)) return "INCOMPATIBLE WITH ULTRA INSTINCT";
        return "UNLOCKED";
    }
}
