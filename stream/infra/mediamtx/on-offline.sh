#!/bin/sh
# Runs when a publisher leaves, on purpose or not. STREAM-SERVICE decides what it means.
wget -q -T 3 -O /dev/null --header 'Content-Type: application/json' \
  --post-data "{\"event\":\"offline\",\"path\":\"$MTX_PATH\"}" "$STREAM_EVENTS_URL" 2>/dev/null \
  || echo "stream $G1: STREAM-SERVICE not reached for 'offline'"
