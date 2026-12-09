# Edge Security Policy

## Overview

`EdgePolicy` applies a per-IP token bucket, token authentication, user/order ownership checks, and positive-allowlist validation for order requests.

## Requirements

- JDK 17 or later.
- The course-provided `Main` definitions referenced by `EdgePolicy.evaluate`: `Main.Request` and `Main.Decision`.

The uploaded `EdgePolicy.java` file does not include those `Main` definitions, so this source by itself is not buildable. Include the permitted required assignment files in the repository and explain which were provided.

## Design notes

Rate limiting runs before authentication and schema validation. The bucket refills by elapsed time up to capacity. Authorization permits an admin or the owner named in a supported route. POST order bodies accept only `item` and `amount`, reject duplicate and unknown keys, and enforce allowed value ranges.

## Tests

The test folder includes minimal test-only definitions for `Main.Request` and `Main.Decision`; these are not presented as the missing course scaffold. Run the policy tests from this directory:

```sh
javac -d /tmp/edge-policy-tests EdgePolicy.java tests/Main.java tests/EdgePolicyTest.java
java -cp /tmp/edge-policy-tests EdgePolicyTest
```

They cover token refill, ownership and admin access, unknown and duplicate schema keys, the amount limit, and allowed/forbidden/unauthenticated pipeline decisions.

## Attribution and verification

Confirm which policy methods you implemented and identify any provided request/decision classes. The test-only types allow the policy logic to be exercised but do not replace the assignment's original `Main` implementation.
