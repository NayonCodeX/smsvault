<div align="center">

# 📩 SMSVault

**Back up, search and export your own SMS messages — offline and private.**

![Version](https://img.shields.io/badge/version-1.0.0-4DD0E1)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84)
![Offline](https://img.shields.io/badge/100%25-offline-blue)
![No Internet](https://img.shields.io/badge/internet%20permission-none-red)

### ⬇️ [Download SMSVault APK](https://github.com/NayonCodeX/smsvault/releases/download/v1.0.0/SMSVault-v1.0.0-debug.apk)

Download → tap → install. If Android asks, allow **Install unknown apps**.

</div>

---

## ✨ Features

- 📥 **Full backup** — every SMS on your phone (inbox + sent) saved in one tap
- 🔍 **Instant search** — find old messages by number or text
- 💾 **Export to Downloads** — backup file saved as JSON in `Downloads/SMSVault/`, easy to copy anywhere
- 🔒 **Private by design** — no internet permission at all; your messages never leave your phone unless you export them yourself
- 📊 **At a glance** — total message count and last backup time on the home screen
- 🌙 **Dark, simple UI** — Bengali labels, big readable text

## 📱 How to use

1. Install the APK and open SMSVault.
2. Allow the **SMS permission** when asked (needed to read your own messages for backup).
3. Tap **⬇ এখনই ব্যাকআপ করো** — your backup is saved to `Downloads/SMSVault/`.
4. Use the search box anytime to find an old message.

> SMSVault only reads **your own** SMS through Android's official SMS provider. It never sends, deletes or intercepts messages, and it cannot see WhatsApp/Messenger chats — those are not SMS.

## 🛠️ Build from source

The APK is built automatically by GitHub Actions on every release. To build locally you need JDK 17 and the Android SDK (API 34):

```bash
gradle assembleDebug
```

## 👤 Credit

Made by **Nayon Ahamed (NayonCodeX)**

- GitHub: https://github.com/NayonCodeX
- Facebook: https://www.facebook.com/profile.php?id=100090252753097

Free to use and share.
