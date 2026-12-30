import com.flashdengames.adtest.PostMatchAdGate;
import static com.flashdengames.adtest.PostMatchAdGate.Entitlement.*;
import static com.flashdengames.adtest.PostMatchAdGate.Decision.*;

public class PostMatchAdGateTest {
    private static int total;
    private static void expect(PostMatchAdGate.Decision actual, PostMatchAdGate.Decision expected) {
        total++;
        if (actual != expected) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
    private static PostMatchAdGate.Decision exit(PostMatchAdGate g, String id, PostMatchAdGate.Entitlement e,
                                                boolean ready, long time) {
        return g.onExit(id, true, true, false, false, false, e, ready, time);
    }
    public static void main(String[] args) {
        PostMatchAdGate g = new PostMatchAdGate();
        expect(g.onExit("unfinished", false, true, false, false, false, FREE, true, 0), UNSAFE_TRANSITION);
        expect(g.onExit("results-only", true, false, false, false, false, FREE, true, 1), UNSAFE_TRANSITION);
        expect(g.onExit("spectator", true, true, true, false, false, FREE, true, 2), UNSAFE_TRANSITION);
        expect(g.onExit("cash", true, true, false, true, false, FREE, true, 3), UNSAFE_TRANSITION);
        expect(g.onExit("rematch", true, true, false, false, true, FREE, true, 4), UNSAFE_TRANSITION);
        expect(exit(g, "", FREE, true, 5), UNSAFE_TRANSITION);
        expect(exit(g, "  ", FREE, true, 5), UNSAFE_TRANSITION);
        expect(exit(g, "unknown", UNKNOWN, true, 6), NOT_FREE);
        expect(exit(g, "premium", PREMIUM, true, 7), NOT_FREE);
        expect(exit(g, "game-1", FREE, true, 8), RATE_LIMIT);
        expect(exit(g, "game-1", FREE, true, 9), DUPLICATE);
        expect(exit(g, "game-2", FREE, false, 10), NOT_READY);
        expect(exit(g, "game-2", FREE, true, 11), DUPLICATE);  // no delayed ad after the original exit
        expect(exit(g, "game-3", FREE, true, 12), SHOW);
        expect(exit(g, "game-4", FREE, true, 13), RATE_LIMIT);
        expect(exit(g, "game-5", FREE, true, 14), RATE_LIMIT);
        expect(exit(g, "game-6", PREMIUM, true, 150_000), NOT_FREE);
        expect(exit(g, "game-7", FREE, true, 150_001), SHOW);
        g.resetSession();
        expect(exit(g, "session2-1", FREE, true, 150_002), RATE_LIMIT);
        expect(exit(g, "session2-2", FREE, true, 150_003), RATE_LIMIT);
        expect(exit(g, "session2-3", FREE, true, 270_002), SHOW);
        System.out.println("PASS: " + total + " post-match ad policy assertions");
    }
}
