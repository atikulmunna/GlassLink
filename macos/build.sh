#!/bin/zsh
# Builds GlassLink.app with SwiftPM. Uses Xcode's toolchain when Xcode is installed (the macOS 27
# SDK's SwiftUI macros ship only with Xcode), otherwise the Command Line Tools.
#   ./build.sh            build into ./build.noindex/GlassLink.app (this Mac's architecture)
#   ./build.sh install    build, copy to /Applications (or ~/Applications) and relaunch
#   ./build.sh run        build and launch from the build folder
#
# Environment:
#   UNIVERSAL=1           build for Apple silicon and Intel
#   SIGN_IDENTITY="Developer ID Application: Name (TEAMID)"
#                         sign for distribution (hardened runtime, timestamp); default is ad-hoc
set -euo pipefail
cd "${0:A:h}"

if [[ -z "${DEVELOPER_DIR:-}" && -d /Applications/Xcode.app ]]; then
  export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer
fi

APP_NAME=GlassLink
APP="build.noindex/$APP_NAME.app"
BUNDLE_ID=$(/usr/libexec/PlistBuddy -c "Print :CFBundleIdentifier" Resources/Info.plist)

if [[ "${UNIVERSAL:-0}" == "1" ]]; then
  ARCH_FLAGS=(--arch arm64 --arch x86_64)
else
  ARCH_FLAGS=(--arch "$(uname -m)")
fi

# Record source paths relative to this folder: Swift (#file, #filePath, debug info), C
# (__FILE__ in the bundled C libraries) and the linker's debug map would otherwise embed the
# builder's home folder, and with it their user name, in the app.
PATH_FLAGS=(
  -Xswiftc -file-prefix-map -Xswiftc "$PWD=."
  -Xcc "-ffile-prefix-map=$PWD=."
  -Xlinker -oso_prefix -Xlinker "$PWD/"
)

swift build -c release --product "$APP_NAME" "${ARCH_FLAGS[@]}" "${PATH_FLAGS[@]}"
BIN_DIR="$(swift build -c release "${ARCH_FLAGS[@]}" "${PATH_FLAGS[@]}" --show-bin-path)"

rm -rf "$APP"
mkdir -p "$APP/Contents/MacOS" "$APP/Contents/Resources"
cp "$BIN_DIR/$APP_NAME" "$APP/Contents/MacOS/$APP_NAME"
# The debug map still lists every object file by absolute path; the app doesn't need it.
xcrun strip -x "$APP/Contents/MacOS/$APP_NAME"
cp Resources/Info.plist "$APP/Contents/Info.plist"
# One version for both apps: ../VERSION ("0.1.0" -> build number 100, as on Android).
if [[ -f ../VERSION ]]; then
  VERSION=$(tr -d '[:space:]' < ../VERSION)
  IFS=. read -r V_MAJOR V_MINOR V_PATCH <<< "$VERSION"
  /usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString $VERSION" "$APP/Contents/Info.plist"
  /usr/libexec/PlistBuddy -c "Set :CFBundleVersion $(( ${V_MAJOR:-0} * 10000 + ${V_MINOR:-0} * 100 + ${V_PATCH:-0} ))" "$APP/Contents/Info.plist"
fi
[[ -f Resources/AppIcon.icns ]] && cp Resources/AppIcon.icns "$APP/Contents/Resources/AppIcon.icns"

if [[ -n "${SIGN_IDENTITY:-}" ]]; then
  codesign --force --options runtime --timestamp --sign "$SIGN_IDENTITY" "$APP"
else
  # Ad-hoc signature. The designated requirement names the bundle ID instead of the binary's
  # hash, so Local Network and notification permissions survive rebuilds.
  codesign --force --sign - --requirements "=designated => identifier \"$BUNDLE_ID\"" "$APP"
fi
codesign --verify --strict "$APP"
echo "Built $APP ($(lipo -archs "$APP/Contents/MacOS/$APP_NAME"))"

case "${1:-}" in
  install)
    DEST=/Applications
    [[ -w "$DEST" ]] || DEST="$HOME/Applications"
    mkdir -p "$DEST"
    pkill -x "$APP_NAME" 2>/dev/null || true
    sleep 0.5
    rm -rf "$DEST/$APP_NAME.app"
    ditto "$APP" "$DEST/$APP_NAME.app"
    open "$DEST/$APP_NAME.app"
    echo "Installed to $DEST/$APP_NAME.app"
    ;;
  run)
    pkill -x "$APP_NAME" 2>/dev/null || true
    sleep 0.3
    open "$APP"
    ;;
esac
