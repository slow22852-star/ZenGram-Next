# ZenGram

**ZenGram** is an unofficial Android messaging client based on the open-source Telegram Android client. It connects to the Telegram network and uses the Telegram API, while providing its own app name, visual identity, and additional client features.

ZenGram is an independent project and is not affiliated with or endorsed by Telegram.

## Project

- Application name: **ZenGram**
- Platform: Android
- Main build: `:TMessagesProj_App:assembleAfatDebug`
- Main APK artifact: `ZenGram-APK`

## Build configuration

Provide your own Telegram API credentials through GitHub Actions secrets:

- `TELEGRAM_API_ID`
- `TELEGRAM_API_HASH`

Do not commit API credentials, signing keys, or other private configuration to the repository.

## Upstream and licensing

ZenGram is based on the open-source Telegram Android client. The upstream source and protocol documentation remain relevant to the underlying network implementation:

- Telegram Android source: https://github.com/DrKLO/Telegram
- Telegram API documentation: https://core.telegram.org/api
- MTProto documentation: https://core.telegram.org/mtproto
- Security guidelines: https://core.telegram.org/mtproto/security_guidelines

This project retains applicable upstream notices and license obligations. Please review the repository's `LICENSE` and third-party notices before distributing builds.
