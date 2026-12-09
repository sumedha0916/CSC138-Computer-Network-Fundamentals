/** Checks token-bucket refill, ownership checks, schema validation, and pipeline decisions. */
public final class EdgePolicyTest {
    public static void main(String[] args) {
        EdgePolicy policy = new EdgePolicy();
        policy.configureBucket(1, 1.0);
        check(policy.allowRateLimit("192.0.2.1", 0), "first request consumes full bucket");
        check(!policy.allowRateLimit("192.0.2.1", 0), "empty bucket denies immediate next request");
        check(policy.allowRateLimit("192.0.2.1", 1_000), "bucket refills one token after one second");

        policy.registerToken("user-token", "u1", "user");
        policy.registerToken("admin-token", "admin-id", "admin");
        check(policy.checkAuthAndBola("user-token", "/orders/u1") .equals("OK"), "owner can access own route");
        check(policy.checkAuthAndBola("user-token", "/orders/u2").equals("BOLA_FORBIDDEN"),
                "owner cannot access another user's route");
        check(policy.checkAuthAndBola("admin-token", "/users/u2").equals("OK"), "admin can access another user route");
        check(policy.checkAuthAndBola("missing", "/orders/u1").equals("UNAUTHENTICATED"), "unknown token is rejected");

        check(policy.validateSchema("POST", "/orders/u1", "item=book;amount=2"), "valid order body");
        check(!policy.validateSchema("POST", "/orders/u1", "item=book;amount=2;admin=true"),
                "unknown body key is rejected");
        check(!policy.validateSchema("POST", "/orders/u1", "item=book;amount=2;amount=3"),
                "duplicate body key is rejected");
        check(!policy.validateSchema("POST", "/orders/u1", "item=book;amount=10001"),
                "amount above maximum is rejected");

        policy.configureBucket(20, 0);
        Main.Decision allowed = policy.evaluate(request("u1", "user-token", "/orders/u1", "POST", "item=book;amount=2"));
        check(allowed.allowed && allowed.status == 200 && allowed.userId.equals("u1"), "valid request is allowed");
        Main.Decision forbidden = policy.evaluate(request("u1", "user-token", "/orders/u2", "GET", "-"));
        check(!forbidden.allowed && forbidden.status == 403, "cross-user request is forbidden");
        Main.Decision unauthenticated = policy.evaluate(request("u1", "-", "/orders/u1", "GET", "-"));
        check(!unauthenticated.allowed && unauthenticated.status == 401, "missing token is unauthenticated");
        System.out.println("EdgePolicyTest: PASS");
    }

    private static Main.Request request(String ip, String token, String path, String method, String body) {
        return new Main.Request(ip, 10_000, token, path, method, body);
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
