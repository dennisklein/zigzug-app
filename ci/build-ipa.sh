#!/bin/sh
# Builds the iPhone app on a Mac, with the version from app/build.gradle.kts.
# The result is build/zigzug-unsigned.ipa. An iPhone installs it only after somebody signs it.
set -eu
cd "$(dirname "$0")/.."

setting() { sed -n "s/^ *$1 = \"*\([^\"]*\)\"*\$/\1/p" app/build.gradle.kts; }

rm -rf build/Zigzug.xcarchive build/Payload build/zigzug-unsigned.ipa
xcodebuild archive -project ios/Zigzug.xcodeproj -scheme Zigzug -archivePath build/Zigzug.xcarchive \
  -destination "generic/platform=iOS" CODE_SIGNING_ALLOWED=NO \
  MARKETING_VERSION="$(setting versionName)" CURRENT_PROJECT_VERSION="$(setting versionCode)"

cd build
mv Zigzug.xcarchive/Products/Applications Payload
zip -qry zigzug-unsigned.ipa Payload
echo "Version $(plutil -extract CFBundleShortVersionString raw Payload/Zigzug.app/Info.plist)" \
  "($(plutil -extract CFBundleVersion raw Payload/Zigzug.app/Info.plist))"
unzip -l zigzug-unsigned.ipa
