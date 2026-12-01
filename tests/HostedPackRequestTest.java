import com.kodari.dragonuniverse.visual.HostedPackRequest;
import java.util.UUID;

public class HostedPackRequestTest {
    public static void main(String[] args) {
        HostedPackRequest offer = new HostedPackRequest();
        UUID unrelated = UUID.randomUUID();
        assert offer.status().equals("REQUESTED");
        offer.acknowledge(unrelated, "SUCCESSFULLY_LOADED");
        assert !offer.loaded();
        for (String phase : new String[]{"ACCEPTED", "DOWNLOADED"}) {
            offer.acknowledge(offer.id(), phase);
            assert offer.status().equals(phase) && !offer.loaded();
        }
        offer.acknowledge(offer.id(), "SUCCESSFULLY_LOADED");
        offer.acknowledge(unrelated, "DECLINED");
        assert offer.loaded();
        offer.acknowledge(offer.id(), "DISCARDED");
        assert !offer.loaded();
        HostedPackRequest reconnect = new HostedPackRequest();
        reconnect.acknowledge(offer.id(), "SUCCESSFULLY_LOADED");
        assert !reconnect.loaded();
        System.out.println("Hosted pack request isolation and reconnect assertions passed");
    }
}
