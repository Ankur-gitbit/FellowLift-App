#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
PORT=8080
echo "Starting FellowLift Web PWA at http://localhost:$PORT/ ..."
(sleep 1 && (open "http://localhost:$PORT/" 2>/dev/null || xdg-open "http://localhost:$PORT/" 2>/dev/null || true)) &
if command -v python3 >/dev/null 2>&1; then
  python3 -m http.server "$PORT" --bind 127.0.0.1
elif command -v python >/dev/null 2>&1; then
  python -m http.server "$PORT" --bind 127.0.0.1
else
  echo "Install Python 3 or open index.html directly in your browser."
  exit 1
fi
