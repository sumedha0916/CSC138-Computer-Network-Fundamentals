import java.util.List;

/** Direct checks of topology updates, route construction, and snapshot generations. */
public final class RoutingControllerTest {
    public static void main(String[] args) {
        RoutingController controller = new RoutingController();
        AuditRecord init = controller.handle(new InitialTopology("init",
                List.of("A", "B", "C", "D"),
                List.of(new Link("A", "B", 2), new Link("B", "C", 1), new Link("A", "C", 5))));
        check(init.generation() == 1, "initial generation");

        ForwardingSnapshot first = controller.current();
        RouteEntry viaB = first.route("A", "C");
        check(viaB.reachable() && "B".equals(viaB.nextHop()) && viaB.cost() == 3L,
                "shortest path uses B with cost 3");
        RouteEntry self = first.route("A", "A");
        check(self.reachable() && "A".equals(self.nextHop()) && self.cost() == 0L,
                "self route has zero cost");
        check(!first.route("A", "D").reachable(), "disconnected router is unreachable");

        AuditRecord down = controller.handle(new LinkChange("down", "B", "C", false, 0));
        check(down.generation() == 2, "link event advances generation once");
        RouteEntry direct = controller.current().route("A", "C");
        check(direct.reachable() && "C".equals(direct.nextHop()) && direct.cost() == 5L,
                "route changes to direct link after B-C goes down");
        check(first.route("A", "C").cost() == 3L, "previous immutable snapshot stays unchanged");
        System.out.println("RoutingControllerTest: PASS");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
