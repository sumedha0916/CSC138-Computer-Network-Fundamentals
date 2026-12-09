# Metered Chat Gateway

## Overview

A Java 21 HTTP gateway that accepts `POST /chat` plain-text queries, resolves a user's tier, atomically reserves quota in Redis, and forwards allowed requests to an OpenAI-compatible endpoint.

## Requirements

- JDK 21, for virtual-thread executors.
- Course-compatible WHOIS, Redis, RFC 868 Time, and fLLM services.
- The backend port defaults are in `Gateway.java`; environment variables `WHOIS_PORT`, `REDIS_PORT`, and `TIME_PORT` can override the corresponding defaults.

## Run

From the directory containing `Gateway.java`:

```sh
java Gateway.java --help
java Gateway.java [--port PORT] [--server URL] [--model MODEL] [--timeout SECONDS]
```

The default listener is port 8080. The gateway will not serve a complete request unless its backend services and fLLM endpoint are available.

## Request flow

The server validates the request line, headers, content length, user ID, content type, and nonblank query. It obtains the current fixed window, then runs WHOIS tier lookup and Redis `INCR` concurrently. The atomic increment result is compared with the tier limit; only an allowed request reaches the fLLM client.

## Attribution

The uploaded source marks startup/configuration, common response helpers, and `FakeLLMClient` as provided. It marks the request handler and HTTP, Time, WHOIS, and Redis protocol methods as assignment work. The repository preserves that attribution boundary.

## Tests

Run the protocol tests from this directory:

```sh
javac -d /tmp/gateway-tests Gateway.java tests/GatewayProtocolTest.java
java -cp /tmp/gateway-tests GatewayProtocolTest
```

They cover UTF-8 request body length, duplicate-header rejection, bare-LF rejection, response headers, and byte-oriented response length. They do not start the WHOIS, Redis, Time, or fLLM services, so backend coordination and quota enforcement are not covered by this test.

## Limitations / next steps

Document how to start the course backend services and capture one normal request and one over-limit response. Explain any real failure you diagnosed only if you personally observed it.
