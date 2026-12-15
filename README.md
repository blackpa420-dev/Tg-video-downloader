# TG Video Downloader

Android app built with Kotlin, Jetpack Compose and TDLib.

## Features in this build
- Telegram phone-number sign-in with login code, 2-step verification and email verification
- Main and archived chat lists available to the signed-in account
- Browse video messages and video documents in chat history
- Search video messages in a chat
- Thumbnail loading
- Single and batch download queue
- Pause and resume queued downloads
- Save downloaded videos to the Android gallery
- Android Keystore encrypted storage for the Telegram API hash

## Telegram API configuration
The Telegram API ID is configured in the app. On first launch, enter the API hash obtained from https://my.telegram.org. The hash is encrypted locally using Android Keystore. Never share login codes or your 2-step verification password.

## Build
GitHub Actions builds a debug APK on pushes to `main`. Open the repository's Actions tab and download the `TGVideoDownloader-debug` artifact from a successful run.

## Important
- This is an independent third-party client, not an official Telegram app.
- The app can only access chats available to the account that signs in.
- It does not bypass Telegram protected-content restrictions.
- TDLib Android binaries are supplied by the `io.github.tdlib-android` package.
