# Release Signing Guide

SupTo Gallery can be built and installed without configuring a private release key. The Debug APK is produced on every successful build and is suitable for testing.

A private signing key is only needed when you want GitHub Actions to produce a signed Release APK.

## 1. Create a keystore

Create a keystore on your own trusted computer. Keep the file and passwords private and make secure backups.

Example using JDK 17's `keytool`:

```bash
keytool -genkeypair -v \
  -keystore SupTo-Gallery-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias supto-gallery
```

Choose your own strong passwords. Do not paste passwords or keystore contents into chat, issues, pull requests, or source files.

## 2. Encode the keystore

Linux:

```bash
base64 -w 0 SupTo-Gallery-release.jks
```

macOS:

```bash
base64 < SupTo-Gallery-release.jks | tr -d '\n'
```

Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("SupTo-Gallery-release.jks"))
```

Copy the complete Base64 output for the repository secret. The Base64 value is sensitive because it can be decoded back into the private key.

## 3. Add repository secrets

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret name | Value |
| --- | --- |
| `SUPTO_RELEASE_KEYSTORE_BASE64` | Base64-encoded keystore file |
| `SUPTO_RELEASE_STORE_PASSWORD` | Keystore password |
| `SUPTO_RELEASE_KEY_ALIAS` | Key alias (for the example above: `supto-gallery`) |
| `SUPTO_RELEASE_KEY_PASSWORD` | Private-key password |

Never commit the keystore, passwords, or Base64 output. The repository's `.gitignore` excludes common keystore file extensions.

## 4. Build a signed Release APK

Open **Actions → Android Build → Run workflow**. After a successful run, download the `supto-gallery-apks` artifact. When all four secrets are valid and the keystore is decoded successfully, the archive contains `app-release.apk`.

If signing is not configured, the workflow builds `app-release-unsigned.apk` instead. The Debug APK is built either way.

## Protect future updates

Back up the keystore and both passwords in at least two secure locations. Keep using the same signing key for future updates to the same installed app. Losing the key can prevent installing a signed update over an existing installation signed with that key.
