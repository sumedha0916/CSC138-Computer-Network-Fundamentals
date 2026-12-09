import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Unit checks for HTTP request framing and UTF-8 response framing; no backends are required. */
public final class GatewayProtocolTest {
    public static void main(String[] args) throws Exception {
        parsesValidUtf8Request();
        rejectsDuplicateHeaders();
        rejectsBareLf();
        writesByteAccurateUtf8Response();
        System.out.println("GatewayProtocolTest: PASS");
    }

    private static void parsesValidUtf8Request() throws Exception {
        byte[] body = "café".getBytes(StandardCharsets.UTF_8);
        String headers = "POST /chat HTTP/1.1\r\nHost: localhost\r\nContent-Length: "
                + body.length + "\r\n\r\n";
        byte[] prefix = headers.getBytes(StandardCharsets.US_ASCII);
        byte[] requestBytes = new byte[prefix.length + body.length];
        System.arraycopy(prefix, 0, requestBytes, 0, prefix.length);
        System.arraycopy(body, 0, requestBytes, prefix.length, body.length);
        Object request = invokeReadRequest(requestBytes);
        check(call(request, "method").equals("POST"), "request method");
        check(call(request, "path").equals("/chat"), "request path");
        check(((byte[]) call(request, "body")).length == 5, "UTF-8 body byte length");
    }

    private static void rejectsDuplicateHeaders() throws Exception {
        String request = "POST /chat HTTP/1.1\r\nContent-Length: 0\r\ncontent-length: 0\r\n\r\n";
        expectRequestFailure(request.getBytes(StandardCharsets.US_ASCII), "duplicate header");
    }

    private static void rejectsBareLf() throws Exception {
        String request = "POST /chat HTTP/1.1\nContent-Length: 0\r\n\r\n";
        expectRequestFailure(request.getBytes(StandardCharsets.US_ASCII), "bare LF");
    }

    private static void writesByteAccurateUtf8Response() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Method method = Gateway.class.getDeclaredMethod("writeResponse", java.io.OutputStream.class,
                int.class, String.class, String.class, Map.class);
        method.setAccessible(true);
        method.invoke(null, output, 200, "OK", "café", Map.of("X-Test", "yes"));
        String response = output.toString(StandardCharsets.UTF_8);
        check(response.startsWith("HTTP/1.1 200 OK\r\n"), "HTTP status line");
        check(response.contains("Content-Length: 5\r\n"), "content length counts UTF-8 bytes");
        check(response.contains("Connection: close\r\n"), "connection close header");
        check(response.endsWith("\r\n\r\ncafé"), "response body and header separator");
    }

    private static Object invokeReadRequest(byte[] bytes) throws Exception {
        Method method = Gateway.class.getDeclaredMethod("readRequest", java.io.InputStream.class);
        method.setAccessible(true);
        return method.invoke(null, new ByteArrayInputStream(bytes));
    }

    private static Object call(Object target, String name) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(target);
    }

    private static void expectRequestFailure(byte[] bytes, String description) throws Exception {
        try {
            invokeReadRequest(bytes);
            throw new AssertionError("expected rejection: " + description);
        } catch (InvocationTargetException exception) {
            check(exception.getCause() instanceof java.io.IOException, description + " raises IOException");
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
