#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BUILD_DIR="/tmp/fellowlift_mac_build"
APP_DIR="$BUILD_DIR/FellowLift.app"
ICONSET="$BUILD_DIR/FellowLift.iconset"
STAGE_DIR="$BUILD_DIR/dmg_stage"
DMG_TMP="$BUILD_DIR/FellowLift-v1.35.0-macOS-arm64.dmg"
DMG_OUT="$ROOT/dist/FellowLift-v1.35.0-macOS-arm64.dmg"
LOCAL_APP="$ROOT/apple/macOS/FellowLift.app"

rm -rf "$BUILD_DIR" "$ROOT/apple/macOS/build"
mkdir -p "$APP_DIR/Contents/MacOS" "$APP_DIR/Contents/Resources/web" "$ICONSET" "$STAGE_DIR" "$ROOT/dist"

# Build multi-resolution macOS .icns icon from FellowLift Imperial Gold logo
SRC_ICON="$BUILD_DIR/src_icon.png"
sips -s format png "$ROOT/apple/shared-web/icon-512.png" --out "$SRC_ICON" >/dev/null
for sz in 16 32 128 256 512; do
  sips -z "$sz" "$sz" "$SRC_ICON" --out "$ICONSET/icon_${sz}x${sz}.png" >/dev/null
  sz2=$((sz * 2))
  if [ "$sz2" -le 512 ]; then
    sips -z "$sz2" "$sz2" "$SRC_ICON" --out "$ICONSET/icon_${sz}x${sz}@2x.png" >/dev/null
  fi
done
sips -z 1024 1024 "$SRC_ICON" --out "$ICONSET/icon_512x512@2x.png" >/dev/null
iconutil -c icns "$ICONSET" -o "$APP_DIR/Contents/Resources/FellowLift.icns"

# Copy plist, offline web bundle & installation READMEs
cp "$ROOT/apple/macOS/Info.plist" "$APP_DIR/Contents/Info.plist"
cp -R "$ROOT/apple/shared-web/"* "$APP_DIR/Contents/Resources/web/"
cp "$ROOT/INSTALL_INSTRUCTIONS.md" "$APP_DIR/Contents/Resources/INSTALL_INSTRUCTIONS.md"
cp "$ROOT/README_IOS.md" "$APP_DIR/Contents/Resources/README_IOS.md"

# Compile native arm64 Swift + AppKit + WebKit executable
swiftc -O -target arm64-apple-macos13.0 \
  -framework Cocoa -framework WebKit \
  "$ROOT/apple/macOS/main.swift" \
  -o "$APP_DIR/Contents/MacOS/FellowLift"

# Ad-hoc sign so Gatekeeper runs cleanly locally
xattr -cr "$APP_DIR"
codesign --force --deep --sign - "$APP_DIR"

# Create drag-and-drop .dmg installer with installation guides
cp -R "$APP_DIR" "$STAGE_DIR/"
ln -s /Applications "$STAGE_DIR/Applications"
cp "$ROOT/INSTALL_INSTRUCTIONS.md" "$STAGE_DIR/INSTALL_INSTRUCTIONS.md"
cp "$ROOT/README_IOS.md" "$STAGE_DIR/README_IOS.md"
hdiutil create -volname "FellowLift v1.35.0" -srcfolder "$STAGE_DIR" -ov -format UDZO "$DMG_TMP"
cp "$DMG_TMP" "$DMG_OUT"
rm -rf "$LOCAL_APP" && cp -R "$APP_DIR" "$LOCAL_APP"

echo "Built: $LOCAL_APP"
echo "DMG:   $DMG_OUT"
