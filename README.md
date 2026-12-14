# CipherVault

A multi-vault Android app written in Kotlin and Jetpack Compose, with PIN-based vault routing.

> **Status: prototype. Do not store real sensitive data in it yet.**

## Features
- Multiple vaults, each opened with its own credential
- AES-256-GCM encryption
- Biometric unlock
- Disguise screens (calculator, notes, flashlight)
- Intruder logging on failed attempts

## Key derivation
PBKDF2-HMAC-SHA256 (100,000 iterations, per-vault salt), then HMAC-SHA256 with an Android Keystore key.

## Limitations
- Short PINs remain weak against an attacker who can run code as this app.
- Vaults are bound to the device and are lost if the app is uninstalled or its data cleared.
- PBKDF2 iterations are below OWASP guidance (600,000), in exchange for faster unlocking.
- No independent security audit.

## Build
1. Open the folder in Android Studio and let Gradle sync.
2. Run the app, or build a debug APK from the Build menu.

Built with Google AI Studio.
