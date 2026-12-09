# DayNote Privacy Policy

**Effective Date:** December 8, 2026  
**App Name:** DayNote – Personal Journal & Diary  
**Application ID:** `com.daynote.vkmzrq`

## 1. Private Local-First Architecture
DayNote is designed from the ground up as a private, offline-first personal journal, diary, mood tracker, habit tracker, and memory organizer. Your personal writings and memories belong strictly to you and are stored **locally in app-private storage** on your Android device:
- **Journal & Reflection Content:** Diary entries, autosaved drafts, notes, gratitude entries, writing prompts, custom templates, tags, categories, moods, habits, and personal goals.
- **Media Attachments:** Photos, videos, and voice/audio recordings you attach to entries or memories are copied into app-private storage on your device.
- **App Security Preferences:** Optional salted PBKDF2 4-digit PIN hash, security recovery question/answer hash, biometric unlock toggle, and reminder schedules.

## 2. Google Sign-In Authentication
DayNote uses **Google Sign-In** (via Android Credential Manager and Firebase Authentication) solely to verify your identity when unlocking your account session. Your basic profile details (display name and email address) personalize your local journal header and manage your session. Your diary content and media remain stored locally on your device.

## 3. Zero Cloud Upload & No AI Data Sharing
- **No Cloud Journal Sync:** DayNote does **not** upload your journal entries, memories, photos, videos, voice notes, moods, or personal notes to external servers.
- **No AI Training or LLM APIs:** DayNote uses no AI or LLM APIs. Your writing never leaves your device for model processing or training.
- **No Advertising or Behavioral Tracking SDKs:** DayNote contains no third-party advertising networks or behavioral analytics trackers.

## 4. Google Play Billing
Optional **DayNote Pro** subscriptions or lifetime purchases are processed securely through **Google Play Billing**. DayNote receives only purchase entitlement status and order confirmation tokens from Google Play Services and never handles or stores your payment card details.

## 5. Device Permissions
DayNote requests only permissions strictly required for features you choose to use:
- **Android Photo Picker / Media Selection:** Used only when you attach a photo, video, or audio file inside the journal or memories editor.
- **Microphone (`RECORD_AUDIO` – Optional):** Requested at runtime only when you record an optional voice memo.
- **Notifications (`POST_NOTIFICATIONS` – Optional):** Used only for local journaling, gratitude, and habit reminders scheduled on your device. Private entry content is never shown in notifications.
- **Biometric (`USE_BIOMETRIC` – Optional):** Used only if you enable fingerprint/face unlock for the local App PIN Lock.

## 6. User Control: Export, Delete Data & Delete Account
- **Export & Backup:** Export your journal to PDF, plain text (`.txt`), or JSON backup at any time via **Profile → Export, Backup & Storage**.
- **Delete All Data:** Permanently wipe all local journal entries, memories, notes, attachments, moods, habits, goals, and reminders inside the app (**Profile → Export, Backup & Storage → Delete All Personal Data**) or see [Delete Data Instructions](./delete-data.md).
- **Delete Account:** Permanently delete your DayNote account session, local profile, PIN lock, and all associated personal data inside the app (**Profile → Account & Legal → Delete Account**) or see [Delete Account Instructions](./delete-account.md).

## 7. Contact & Support
For privacy or data deletion inquiries, contact: `gadgetexplorerpro@gmail.com`
