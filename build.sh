#!/bin/bash
set -eu
sdk=${SDK:-/tmp/sdk}
tools=$sdk/android-15
jar=$sdk/android-35/android.jar
out=$(mktemp -d)
ver=$(grep -o 'versionName="[^"]*"' AndroidManifest.xml | cut -d'"' -f2)
dest=${OUT_DIR:-..}
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes"
java -jar "$sdk/ecj.jar" -nowarn -proc:none -1.8 -bootclasspath "$jar:$tools/core-lambda-stubs.jar" -d "$out/classes" Main.java UpdateFile.java MidanJob.java
"$tools/d8" --min-api 26 --lib "$jar" --output "$out" "$out"/classes/ye/field/midan/*.class
"$tools/aapt" package -f -S res -M AndroidManifest.xml -I "$jar" -F "$out/base.apk"
(cd "$out"; zip -q base.apk classes.dex)
"$tools/zipalign" -f 4 "$out/base.apk" "$out/ready.apk"
: "${SIGN_DIR:?Specify private signing directory}"
"$tools/apksigner" sign --ks "$SIGN_DIR/midan.p12" --ks-pass "file:$SIGN_DIR/pass" --out "$dest/Midan-$ver.apk" "$out/ready.apk"
"$tools/apksigner" verify --print-certs "$dest/Midan-$ver.apk"
