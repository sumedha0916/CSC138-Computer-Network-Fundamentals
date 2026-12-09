#!/usr/bin/env sh
set -eu

ROOT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR=$(mktemp -d)
trap 'rm -rf "$BUILD_DIR"' EXIT HUP INT TERM

run_project() {
  project=$1
  test_class=$2
  shift 2
  mkdir -p "$BUILD_DIR/$project"
  (
    cd "$ROOT_DIR/projects/$project"
    if command -v javac >/dev/null 2>&1; then
      javac -d "$BUILD_DIR/$project" "$@"
    else
      java -m jdk.compiler/com.sun.tools.javac.Main -d "$BUILD_DIR/$project" "$@"
    fi
    java -cp "$BUILD_DIR/$project" "$test_class"
  )
}

run_project reliable-udp-sender SenderIntegrationTest sender.java tests/SenderIntegrationTest.java
run_project link-state-routing RoutingControllerTest cpe.java tests/RoutingControllerTest.java
run_project metered-gateway GatewayProtocolTest Gateway.java tests/GatewayProtocolTest.java
run_project edge-policy EdgePolicyTest EdgePolicy.java tests/Main.java tests/EdgePolicyTest.java
run_project tcp-echo TcpEchoIntegrationTest EchoClient.java EchoServer.java tests/TcpEchoIntegrationTest.java

printf '%s\n' 'All portfolio project tests passed.'
