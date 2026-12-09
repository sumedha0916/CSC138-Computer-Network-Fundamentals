# Reliable UDP File Sender

## Overview

This Java sender transfers a file as numbered DATA segments through a configured UDP proxy. It uses cumulative acknowledgments, a sliding window, retransmission, congestion-window control, and RTT-based timeout estimation.

## Requirements

- JDK 17 or later.
- The course-compatible proxy and receiver services. They are not included in this source bundle; DATA is sent through the proxy.

## Build and run

Keep the public class filename as `sender.java` (lowercase `sender`). From the directory containing the file:

```sh
java sender.java --help
java sender.java <proxy_host> <proxy_port> <file_path> [--max-window <segments>] [--transfer-id <id>] [--verbose]
```

The program sends `BEGIN`, then DATA segments, then `END`. Use the assignment’s proxy/receiver setup and transfer ID conventions when demonstrating it.

## Design notes

- `base` is the oldest unacknowledged sequence number; `nextSeqNum` is the first sequence number not yet sent.
- The sender limits outstanding data by both `cwnd` and the configured maximum window.
- Three duplicate ACKs trigger fast retransmit. Timeout backs off the RTO and retransmits outstanding data.
- RTT samples from retransmitted segments are ignored to avoid ambiguous samples.
- Protocol state shared with the ACK reader is guarded by `stateLock`.

## Tests

Run the local integration test from this directory:

```sh
javac -d /tmp/sender-tests sender.java tests/SenderIntegrationTest.java
java -cp /tmp/sender-tests SenderIntegrationTest
```

The test uses a local fake UDP proxy to check a 1,037-byte two-segment transfer, payload encoding, ACK progression, BEGIN/DATA/END messages, and an empty-file transfer. It does not simulate packet loss or verify retransmission behavior.

## Attribution

The uploaded source includes comments identifying some I/O helpers as provided. Identify the assignment scaffold and state exactly which protocol logic you implemented. The included test results do not establish loss or retransmission behavior.

## Limitations / next steps

The sender alone is not a complete demo environment. Add clear setup instructions or links for the compatible proxy and receiver, plus one real transfer trace.
