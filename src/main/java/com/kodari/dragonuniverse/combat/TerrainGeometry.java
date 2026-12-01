package com.kodari.dragonuniverse.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bounded, reusable integer footprints; the server decides which blocks may be edited. */
public final class TerrainGeometry {
    private TerrainGeometry() {}
    public static final int MAX_RADIUS=8;
    public enum Shape { SPHERE, CRATER, TUNNEL_X, TUNNEL_Y, TUNNEL_Z }
    public record Offset(int x,int y,int z) {
        int distanceSquared(){return x*x+y*y+z*z;}
    }
    private record Key(Shape shape,int radius) {}
    private static final Map<Key,List<Offset>> CACHE=new HashMap<>();
    public static int radius(int base,double power){
        if(!Double.isFinite(power)||power<=0)return 0;
        return Math.min(MAX_RADIUS,(int)Math.round(Math.max(0,Math.min(MAX_RADIUS,base))*Math.sqrt(power/18.0)));
    }
    public static int limit(int cap,double power){
        if(!Double.isFinite(power)||power<=0)return 0;
        return Math.min(Math.max(0,Math.min(64,cap)),Math.max(1,(int)Math.ceil(power*.9)));
    }
    public static Shape shape(boolean beam,double x,double y,double z){
        if(beam){
            if(Math.abs(y)>=Math.abs(x)&&Math.abs(y)>=Math.abs(z))return Shape.TUNNEL_Y;
            return Math.abs(x)>=Math.abs(z)?Shape.TUNNEL_X:Shape.TUNNEL_Z;
        }
        return y<-.35?Shape.CRATER:Shape.SPHERE;
    }
    public static List<Offset> offsets(Shape shape,int requestedRadius){
        int radius=Math.max(0,Math.min(MAX_RADIUS,requestedRadius));
        return CACHE.computeIfAbsent(new Key(shape,radius),key->build(key.shape,key.radius));
    }
    private static List<Offset> build(Shape shape,int r){
        var result=new ArrayList<Offset>();
        int depth=Math.max(1,(r+1)/2);
        // Beam cuts are thin cross-sections along the dominant travel axis.
        for(int x=-r;x<=r;x++)for(int y=-r;y<=r;y++)for(int z=-r;z<=r;z++){
            int rr=r*r;
            boolean inside=switch(shape){
                case SPHERE -> x*x+y*y+z*z<=rr;
                case CRATER -> y<=0&&y>=-depth&&(x*x+z*z)*(long)depth*depth+y*y*(long)rr<=rr*(long)depth*depth;
                case TUNNEL_X -> x==0&&y*y+z*z<=rr;
                case TUNNEL_Y -> y==0&&x*x+z*z<=rr;
                case TUNNEL_Z -> z==0&&x*x+y*y<=rr;
            };
            if(inside)result.add(new Offset(x,y,z));
        }
        result.sort(Comparator.comparingInt(Offset::distanceSquared).thenComparingInt(Offset::y)
            .thenComparingInt(Offset::x).thenComparingInt(Offset::z));
        return List.copyOf(result);
    }
}
