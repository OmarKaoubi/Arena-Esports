#!/bin/sh
# Runs while a creator is publishing. MediaMTX sets MTX_PATH, G1 (the stream id) and RTSP_PORT.
# MTX_QUERY holds the publishing key: never print it, never send it anywhere.

# 1. Tell STREAM-SERVICE. If this call is lost, its periodic check finds the stream anyway.
wget -q -T 3 -O /dev/null --header 'Content-Type: application/json' \
  --post-data "{\"event\":\"online\",\"path\":\"$MTX_PATH\"}" "$STREAM_EVENTS_URL" 2>/dev/null \
  || echo "stream $G1: STREAM-SERVICE not reached for 'online'"

# 2. OBS sends AAC audio over RTMP and WebRTC cannot carry AAC. Copy the video untouched and convert
#    only the audio to Opus. MediaMTX stops this process when the publisher leaves.
exec ffmpeg -nostdin -hide_banner -loglevel error -fflags nobuffer -flags low_delay \
  -rtsp_transport tcp -i "rtsp://127.0.0.1:$RTSP_PORT/$MTX_PATH" \
  -c:v copy -c:a libopus -b:a 128k -ar 48000 -ac 2 \
  -f rtsp -rtsp_transport tcp "rtsp://127.0.0.1:$RTSP_PORT/webrtc/$G1"
