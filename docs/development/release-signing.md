# Release signing

Release signing material never enters the repository or CI logs. This document describes the
maintainer workflow; it does not authorize a release. Publishing remains blocked until the
maintainer signs off the Phase 5 release checklist.

## 1. Create the keystore (once)

Run outside the repository, keep an offline backup and never commit the file:

```bash
keytool -genkeypair \
  -keystore telegravity-release.jks \
  -alias telegravity \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -storetype PKCS12
```

Store the keystore outside the working tree (for example `~/.android-keys/`) and note the
SHA-256 fingerprint with `keytool -list -v -keystore <file>`.

## 2. Provide the signing values locally

Either copy `keystore.properties.example` to `keystore.properties` (git-ignored) at the
repository root:

```properties
storeFile=/absolute/path/to/telegravity-release.jks
storePassword=...
keyAlias=telegravity
keyPassword=...
```

or export the equivalent environment variables for a single build:

```bash
export TELEGRAVITY_KEYSTORE_PATH=/absolute/path/to/telegravity-release.jks
export TELEGRAVITY_KEYSTORE_PASSWORD=...
export TELEGRAVITY_KEY_ALIAS=telegravity
export TELEGRAVITY_KEY_PASSWORD=...
```

`storeFile` is resolved against the repository root when it is not absolute. If the values
are missing or incomplete, `:app:assembleRelease` still compiles but produces an unsigned
APK that cannot be installed; Gradle prints a warning when only part of the configuration is
present.

Never put these values in `local.properties`, shell history, CI workflow files or a commit.
`.gitignore` excludes `keystore.properties`, `*.jks` and `*.keystore`.

## 3. Build and verify

```bash
./gradlew :app:assembleRelease
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk > app-release.apk.sha256
./gradlew cyclonedxBom
```

`cyclonedxBom` writes a CycloneDX SBOM for every module's release runtime classpath to
`build/reports/cyclonedx/bom.json`. Attach that file, the checksums and
`THIRD_PARTY_NOTICES.md` to the release; the SBOM is generated, not committed.

Check that the reported certificate fingerprint matches the keystore fingerprint from step 1
before distributing anything.

## 4. GitHub Actions

The **CI** workflow uploads `telegravity-debug` after the checks pass on a pull request or a
push to `main`. This APK uses Android's debug signing and runs in demo mode.

### Configure release signing once

1. In GitHub **Settings → Environments**, create the `release` environment. Allow deployments
   from version tags (`v*`), require maintainer review, and protect the release tags with a
   repository ruleset that restricts who can create or change them.
2. In the `release` environment, add these secrets from the same keystore you use to sign
   local releases:

   | Secret | Value |
   | --- | --- |
   | `TELEGRAVITY_KEYSTORE_BASE64` | Base64-encoded keystore file |
   | `TELEGRAVITY_KEYSTORE_PASSWORD` | Keystore password |
   | `TELEGRAVITY_KEY_ALIAS` | Signing key alias |
   | `TELEGRAVITY_KEY_PASSWORD` | Signing key password |

   With GitHub CLI authenticated, PowerShell can send the encoded keystore without
   printing it. Run the command from the intended repository checkout and use the local
   path to your keystore.

   ```powershell
   $keystorePath = (Resolve-Path 'C:\path\to\telegravity-release.jks').Path
   [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystorePath)) |
     gh secret set TELEGRAVITY_KEYSTORE_BASE64 --env release
   ```

3. Keep the project's `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` in Actions secrets. The signing
   job accepts them from the repository or the `release` environment.

### Build a signed APK from a version tag

Set the Android version name and increment the version code in
[`AndroidConfig.kt`](../../build-logic/convention/src/main/kotlin/io/github/telegravity/buildlogic/AndroidConfig.kt)
before tagging. Once the workflow is present on the default branch and on the protected tag,
dispatch it.

```bash
gh workflow run release-candidate.yml --ref v1.2.3
```

In a public repository, add `-f allow_public_apk=true` only if the APK may be downloaded
with the project's embedded Telegram API credentials. Everyone with repository read access
can download workflow artifacts. Use a private repository for builds with personal credentials.

Approve the `release` environment deployment when prompted. The run builds TDLib for all
three supported ABIs, verifies the APK signature and checks that the libraries are packaged.
Download `telegravity-release-signed` from the run's **Artifacts** section. It contains the
APK, a SHA-256 checksum, the SBOM and third-party notices. Publishing to GitHub Releases
requires maintainer approval and is a separate step.

## 5. Key hygiene

- Keep at least two offline backups of the keystore and its passwords in separate places.
- Rotate immediately if the keystore or its password leaks; Android only accepts updates
  signed with the same key, so rotation means a new package identity or a key-rotation plan.
- Verify the update path from the previous signed build before every release
  (`adb install -r` over the older APK) and confirm that app data survives.
- Release builds set `allowBackup=false`; downloaded media and the TDLib session remain
  app-private.
- Record release evidence (checksum, certificate fingerprint, device results) outside the
  repository — for example in the release notes or maintainer records — before publishing.

## 6. Release checklist status

The remaining Phase 5 items — publishing signed APKs, SBOM and third-party notices,
installation/privacy/troubleshooting documentation, update verification and store
evaluation — are not done by this workflow and require explicit maintainer authorization.
