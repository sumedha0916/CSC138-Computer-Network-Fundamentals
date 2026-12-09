import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class EdgePolicy {

    private static final class TokenInfo {
        final String userId;
        final String role;

        TokenInfo(String userId, String role) {
            this.userId = userId;
            this.role = role;
        }
    }

    private static final class TokenBucket {
        double tokens;
        long lastMs;

        TokenBucket(double tokens, long lastMs) {
            this.tokens = tokens;
            this.lastMs = lastMs;
        }
    }

    private int bucketCapacity = 5;
    private double refillPerSec = 1.0;
    private final Map<String, TokenInfo> tokens = new HashMap<>();
    private final Map<String, TokenBucket> buckets = new HashMap<>();

    public void configureBucket(int capacity, double refillPerSec) {
        this.bucketCapacity = capacity;
        this.refillPerSec = refillPerSec;
    }

    public void registerToken(String token, String userId, String role) {
        tokens.put(token, new TokenInfo(userId, role));
    }

    /*
     * Stage 1: Per-IP token-bucket rate limiter.
     * - Look up 'ip' in 'buckets'. If absent, create a new TokenBucket starting
     *   full (tokens = bucketCapacity, lastMs = nowMs).
     * - Otherwise, compute elapsedSec = Math.max(0.0, (nowMs - lastMs) / 1000.0),
     *   refill tokens up to bucketCapacity, and update lastMs = nowMs.
     * - If tokens >= 1.0, consume 1.0 token and return true; else return false.
     */
    public boolean allowRateLimit(String ip, long nowMs) {
        TokenBucket bucket = buckets.get(ip);
        if (bucket == null) {
            bucket = new TokenBucket(bucketCapacity, nowMs);
            buckets.put(ip, bucket);
        } else {
            double elapsedSec = Math.max(0.0, (nowMs - bucket.lastMs) / 1000.0);
            bucket.tokens = Math.min(bucketCapacity,
                bucket.tokens + elapsedSec * refillPerSec);
            bucket.lastMs = nowMs;
        }

        if (bucket.tokens >= 1.0) {
            bucket.tokens -= 1.0;
            return true;
        }
        return false;
    }

    /*
     * Stage 2: Authentication and BOLA ownership check.
     * - Return "UNAUTHENTICATED" if token is null, "-", or not in 'tokens'.
     * - Parse path segments after leading '/'. Valid routes start with "users"
     *   or "orders" and have a non-empty second segment (<owner>). Otherwise
     *   return "UNKNOWN_ROUTE".
     * - Fail closed: return "BOLA_FORBIDDEN" unless info.role.equals("admin")
     *   or info.userId.equals(owner).
     * - Return "OK" when authorized.
     */
    public String checkAuthAndBola(String token, String path) {
        if (token == null || token.equals("-")) {
            return "UNAUTHENTICATED";
        }
        TokenInfo info = tokens.get(token);
        if (info == null) {
            return "UNAUTHENTICATED";
        }
        if (path == null || !path.startsWith("/")) {
            return "UNKNOWN_ROUTE";
        }

        String[] segs = path.substring(1).split("/", -1);
        if (segs.length < 2
                || !(segs[0].equals("users") || segs[0].equals("orders"))
                || segs[1].isEmpty()) {
            return "UNKNOWN_ROUTE";
        }

        if ("admin".equals(info.role)
                || (info.userId != null && info.userId.equals(segs[1]))) {
            return "OK";
        }
        return "BOLA_FORBIDDEN";
    }

    /*
     * Stage 3: Positive-allowlist schema validation.
     * - For GET: return true only if body is null, empty, or "-".
     * - For POST to "/orders/...": body must contain semicolon-separated
     *   key=value pairs with no duplicate keys and ONLY the keys "item" and
     *   "amount" (both required).
     *   - "item": 1..32 characters, only [A-Za-z0-9_-].
     *   - "amount": integer in [1, 10000].
     * - Any other method, route, or malformed body returns false.
     */
    public boolean validateSchema(String method, String path, String body) {
        if ("GET".equals(method)) {
            return body == null || body.isEmpty() || body.equals("-");
        }
        if (!"POST".equals(method) || path == null || !path.startsWith("/orders/")
                || body == null || body.isEmpty() || body.equals("-")) {
            return false;
        }

        String[] pairs = body.split(";", -1);
        Set<String> seenKeys = new HashSet<>();
        String item = null;
        String amount = null;
        for (String pair : pairs) {
            int equalsIndex = pair.indexOf('=');
            if (equalsIndex <= 0 || equalsIndex >= pair.length() - 1) {
                return false;
            }
            String key = pair.substring(0, equalsIndex);
            String value = pair.substring(equalsIndex + 1);
            if (!seenKeys.add(key)) {
                return false;
            }
            if (key.equals("item")) {
                item = value;
            } else if (key.equals("amount")) {
                amount = value;
            } else {
                return false;
            }
        }

        if (item == null || amount == null || item.length() < 1 || item.length() > 32) {
            return false;
        }
        for (int i = 0; i < item.length(); i++) {
            char ch = item.charAt(i);
            if (!((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z')
                    || (ch >= '0' && ch <= '9') || ch == '_' || ch == '-')) {
                return false;
            }
        }

        try {
            int parsedAmount = Integer.parseInt(amount);
            return parsedAmount >= 1 && parsedAmount <= 10000;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /*
     * Stage 4: Evaluate the full defense-in-depth pipeline in order:
     * 1. allowRateLimit(req.ip, req.timestampMs) -> false => DENY 429 "RATE_LIMIT"
     * 2. checkAuthAndBola(req.token, req.path):
     *      "UNAUTHENTICATED" => DENY 401 "UNAUTHENTICATED"
     *      any non-"OK"      => DENY 403 <reason>
     * 3. validateSchema(req.method, req.path, req.body) -> false => DENY 400 "SCHEMA_INVALID"
     * 4. Otherwise => ALLOW 200 "OK" with the authenticated user's userId.
     */
    public Main.Decision evaluate(Main.Request req) {
        if (!allowRateLimit(req.ip, req.timestampMs)) {
            return new Main.Decision(false, 429, "RATE_LIMIT", "-");
        }

        String authResult = checkAuthAndBola(req.token, req.path);
        if (authResult.equals("UNAUTHENTICATED")) {
            return new Main.Decision(false, 401, "UNAUTHENTICATED", "-");
        }
        if (!authResult.equals("OK")) {
            return new Main.Decision(false, 403, authResult, "-");
        }

        if (!validateSchema(req.method, req.path, req.body)) {
            return new Main.Decision(false, 400, "SCHEMA_INVALID", "-");
        }

        TokenInfo info = tokens.get(req.token);
        return new Main.Decision(true, 200, "OK", info.userId);
    }
}
