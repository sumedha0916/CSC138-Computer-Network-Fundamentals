/** Minimal test-only definitions for the Main types referenced by EdgePolicy. */
final class Main {
    static final class Request {
        final String ip;
        final long timestampMs;
        final String token;
        final String path;
        final String method;
        final String body;

        Request(String ip, long timestampMs, String token, String path, String method, String body) {
            this.ip = ip;
            this.timestampMs = timestampMs;
            this.token = token;
            this.path = path;
            this.method = method;
            this.body = body;
        }
    }

    static final class Decision {
        final boolean allowed;
        final int status;
        final String reason;
        final String userId;

        Decision(boolean allowed, int status, String reason, String userId) {
            this.allowed = allowed;
            this.status = status;
            this.reason = reason;
            this.userId = userId;
        }
    }
}
