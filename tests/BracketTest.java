import com.kodari.dragonuniverse.world.Bracket;
import java.util.List;
public class BracketTest {public static void main(String[] args){var b=new Bracket<>(List.of(1,2,3,4,5));assert b.nextMatch().a()==1; b.resolve(1); assert b.nextMatch().a()==3;b.resolve(3);assert b.nextMatch().a()==1;b.resolve(3);assert b.nextMatch().a()==3;b.resolve(5);assert b.nextMatch()==null;assert b.champion()==5;var draw=new Bracket<>(List.of(1,2));draw.nextMatch();draw.resolve(null);assert draw.nextMatch()==null&&draw.champion()==null;System.out.println("Tournament bracket assertions passed");}}
