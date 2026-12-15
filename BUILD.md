# Building «مواقيت الصلاة»

This is the source of version 2.9 (version code 16, package `com.weso.salat`).
It has no Gradle project: it builds directly with the Android SDK tools. That keeps the
app small and the build readable, and it is what every release so far has used.

## What you need

- JDK 17 (the build targets Java 8 bytecode with `--release 8`)
- Android SDK build-tools 34.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`)
- Android platform `android-34` (`android.jar`)

## Steps

Set two paths first:

```sh
export JAVA_HOME=/path/to/jdk-17
export SDK=/path/to/android-sdk          # contains build-tools/34.0.0 and platforms/android-34
BT=$SDK/build-tools/34.0.0
PLAT=$SDK/platforms/android-34/android.jar
```

Then, from the folder holding this file:

```sh
# 1. compile the resources
mkdir -p build/gen build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $PLAT \
  --manifest AndroidManifest.xml -R build/res.zip -A assets \
  --java build/gen --auto-add-overlay \
  --min-sdk-version 23 --target-sdk-version 33 \
  --version-code 16 --version-name 2.9

# 2. compile the java sources (R.java comes from the link above)
$JAVA_HOME/bin/javac -encoding UTF-8 --release 8 -classpath $PLAT \
  -d build/classes $(find build/gen src -name '*.java')

# 3. dex
$BT/d8 --min-api 23 --lib $PLAT --release --output build/dex \
  $(find build/classes -name '*.class')

# 4. package
cp build/base.apk build/unaligned.apk
python3 - <<'PY'
import zipfile
with zipfile.ZipFile('build/unaligned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
PY
$BT/zipalign -f 4 build/unaligned.apk build/aligned.apk

# 5. sign
$BT/apksigner sign --ks /path/to/your.keystore --ks-key-alias salat \
  --out build/salat.apk build/aligned.apk
```

The result is about 7.35 MB. Most of it is the three adhan recordings in `res/raw`.

## The signing key

The release keystore is **not** in this archive and never will be. Android only installs
an update over an existing app when the new APK carries the same signing certificate as
the installed one, so every future release must be signed with the same key.

The certificate of the published builds is:

```
SHA-256  09a8058a7b1d5fb544742d1f51676c2cb17fc5aa0222de4f3c788fd31975d2f1
```

Anyone can check a build against it:

```sh
$BT/apksigner verify --print-certs build/salat.apk
```

If you fork this and sign with your own key, the result will not install over the
published app; it installs only as a separate app after the published one is removed.
