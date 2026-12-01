package com.kodari.dragonuniverse.world;
import java.util.*;
/** Sequential single-elimination bracket, one arena, explicit match results. */
public final class Bracket<T> {
 public record Match<T>(T a,T b){}
 private final Deque<T> round=new ArrayDeque<>(),next=new ArrayDeque<>();
 private Match<T> current;private T champion;private boolean finished;
 public Bracket(List<T> entrants){if(entrants.size()<2||entrants.size()>16||new HashSet<>(entrants).size()!=entrants.size())throw new IllegalArgumentException("2–16 unique entrants required");round.addAll(entrants);}
 public Match<T> nextMatch(){if(current!=null)return current;if(finished)return null;while(round.size()<2){if(round.size()==1)next.add(round.remove());if(next.size()<=1){champion=next.poll();finished=true;return null;}round.addAll(next);next.clear();}return current=new Match<>(round.remove(),round.remove());}
 public void resolve(T winner){if(current==null||winner!=null&&!winner.equals(current.a())&&!winner.equals(current.b()))throw new IllegalStateException("No matching result");if(winner!=null)next.add(winner);current=null;}
 public boolean finished(){return finished;}public T champion(){return champion;}
}
