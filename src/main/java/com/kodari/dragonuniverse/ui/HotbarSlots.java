package com.kodari.dragonuniverse.ui;
import java.util.function.IntPredicate;

/** Only an empty hotbar slot may be chosen; never overwrite existing equipment. */
final class HotbarSlots {
    private HotbarSlots(){}
    static int firstEmpty(IntPredicate empty){
        for(int slot=0;slot<9;slot++)if(empty.test(slot))return slot;
        return -1;
    }
}
