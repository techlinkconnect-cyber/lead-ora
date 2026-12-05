# Leadora Android TWA

This directory packages the hosted Leadora web application as an Android Trusted Web Activity.

## Before building

1. Deploy the Leadora web app at `https://app.leadora.com`.
2. Create a release keystore and keep it outside source control.
3. Replace `YOUR_RELEASE_SHA256_FINGERPRINT` in `frontend/public/.well-known/assetlinks.json` with the release keystore certificate fingerprint.
4. Deploy the frontend again so `/.well-known/assetlinks.json` is reachable.
5. Install Android SDK Platform 36 and Build Tools 35.0.0 or newer.

## Build the Android App Bundle

```bash
cd android
export LEADORA_KEYSTORE_PATH=/secure/path/leadora-release.jks
export LEADORA_KEYSTORE_PASSWORD='...'
export LEADORA_KEY_ALIAS=leadora
export LEADORA_KEY_PASSWORD='...'
./gradlew bundleRelease
```

The signed AAB is generated at `app/build/outputs/bundle/release/app-release.aab`. A release keystore is required for Play Console uploads; keep it outside source control and make a secure backup.

If you don't have an upload key, create one and store it securely before building:

```bash
keytool -genkeypair -v -keystore /secure/path/leadora-release.jks \
  -alias leadora -keyalg RSA -keysize 2048 -validity 10000
```

## Digital Asset Links fingerprint

```bash
keytool -list -v -keystore /secure/path/leadora-release.jks -alias leadora
```

After Play App Signing is configured, copy the **app signing certificate** SHA-256 fingerprint from Play Console into `frontend/public/.well-known/assetlinks.json`. Use the upload certificate only if Play App Signing is not used.

The verification file must return JSON at:

```text
https://app.leadora.com/.well-known/assetlinks.json
```
