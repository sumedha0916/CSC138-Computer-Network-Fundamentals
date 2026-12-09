# Link-State Routing Engine

## Overview

A Java 21 line-oriented service for topology initialization, link changes, forwarding-table snapshots, and route queries. Each accepted topology event results in a new generation of route tables.

## Requirements and run

- JDK 21, needed for virtual threads used by the supplied server code.
- The project source file `cpe.java`.

Run from the directory containing `cpe.java`:

```sh
java --source 21 cpe.java [port]
```

The default port is 8080. The service binds to `127.0.0.1`. It reads one JSON message per line and emits one JSON response per line. Supported request types include `INIT`, `LINK_UP`, `LINK_DOWN`, `SNAPSHOT`, and `QUERY`.

## Design notes

Topology events are processed in a synchronized order. The controller captures one graph snapshot, computes a forwarding table for every router using the supplied Dijkstra solver, and publishes one immutable `ForwardingSnapshot` through an `AtomicReference`. Tables include self routes and explicit unreachable entries.

## Attribution

The source identifies `RoutingController.handle` and `ForwardingTableBuilder.build` as student work. It identifies the JSON service, graph, Dijkstra solver, records, and other runtime infrastructure as provided. Preserve that distinction in this repository and in the portfolio case study.

## Tests

Run the controller test from this directory:

```sh
javac -d /tmp/routing-tests cpe.java tests/RoutingControllerTest.java
java -cp /tmp/routing-tests RoutingControllerTest
```

It checks a shortest route, a self route, an unreachable destination, a link-down route change, generation increments, and preservation of an older immutable snapshot.

## Limitations / next steps

The test exercises the controller and table builder directly; it does not send JSON over the socket service or test equal-cost tie-breaking.
