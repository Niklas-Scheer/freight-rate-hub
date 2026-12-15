#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac -d "$work" contracts/src/main/java/io/freightrate/contracts/{Currency,ChargeBasis}.java \
  services/rate-service/src/main/java/io/freightrate/rate/domain/PricingEngine.java scripts/PricingCheck.java
java -cp "$work" PricingCheck
