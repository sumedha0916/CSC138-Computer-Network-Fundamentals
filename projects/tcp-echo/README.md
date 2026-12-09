# TCP Echo Client and Server

## Overview

A small Java TCP example with a line-oriented server and interactive client. The server accepts one client at a time, echoes ordinary lines with an `[ECHO]:` prefix, and closes the session when it receives `exit`.

## Requirements and run

- JDK 17 or later.

Compile the two files:

```sh
javac EchoServer.java EchoClient.java
```

Start the server in one terminal:

```sh
java EchoServer [port]
```

Connect from another terminal:

```sh
java EchoClient [host] [port]
```

The default host is `localhost` and the default port is 8080. The client accepts the host argument first and port second; the server accepts only a port.

## Tests

Run the local integration test from this directory:

```sh
javac -d /tmp/tcp-echo-tests EchoClient.java EchoServer.java tests/TcpEchoIntegrationTest.java
java -cp /tmp/tcp-echo-tests TcpEchoIntegrationTest
```

It starts the server and client against local sockets, checks that the server echoes a line and closes on `exit`, and checks that the client sends input and displays a reply.

## Attribution

Confirm whether these files came from a provided exercise scaffold and describe your changes accurately.

## Limitations / next steps

This is a basic demonstration, not a concurrent production server: it handles one connected client at a time and uses line-delimited text.
