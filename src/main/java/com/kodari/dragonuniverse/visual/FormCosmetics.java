package com.kodari.dragonuniverse.visual;

import com.kodari.dragonuniverse.form.Forms;

/** New models are offered only to viewers who acknowledged the matching archive. */
public final class FormCosmetics {
    private FormCosmetics(){}
    public static String head(String form,boolean advanced){
        if(advanced){
            String custom=switch(form){
                case "beast"->"beast_crown";
                case "legendary_super_saiyan"->"legendary_crown";
                case "ultra_ego"->"ego_crown";
                case "ultra_instinct_sign"->"instinct_sign_crown";
                case "great_ape"->"ape_mask";
                case "orange_namekian"->"orange_antennae";
                case "pure_majin"->"majin_crest";
                case "android_super"->"android_visor";
                case "golden_frieza"->"golden_carapace";
                case "black_frieza"->"black_carapace";
                default->"";
            };
            if(!custom.isEmpty())return custom;
        }
        return switch(form){
            case "super_saiyan","super_saiyan_2","legendary_super_saiyan"->"golden_hair";
            case "super_saiyan_3"->"long_hair";
            case "super_saiyan_4"->"primal_hair";
            case "super_saiyan_god"->"red_hair";
            case "super_saiyan_blue"->"blue_hair";
            case "ultra_instinct","beast"->"silver_hair";
            default->"";
        };
    }
    public static float scale(String form){return .52f*(float)Forms.size(form);}
}
