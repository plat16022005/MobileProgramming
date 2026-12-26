# Privacy Policy for Nihonlish

**Last Updated:** March 2025  
**Application ID:** com.plat.nihonlish  

This Privacy Policy explains how **Nihonlish** ("we", "our") collects, uses, and protects your information.

---

### 1. Information We Collect
- **Account & Profile:**
  - Email address and display name (via Email/Password or Google Sign-In).
  - Optional profile info: avatar, birth date, gender, phone number, and Japanese study level.
  - Profile avatar images are uploaded and stored securely on Cloudinary.
- **Learning Progress:**
  - Study history, completed lessons, daily plans, quiz scores, spaced repetition (SRS) stats, and saved vocabulary.
  - Synced to Google Firebase Firestore and cached locally on your device (Room database).
- **Audio & Microphone (`RECORD_AUDIO`):**
  - Used for speaking practice with the AI tutor ("Hanabi") and pronunciation checks.
  - Processed in real time via Android Speech Recognition.
  - **We do NOT record, store, or share raw audio files.**
- **Camera (`CAMERA`):**
  - Used only for the "Object Scan" feature to recognize everyday items and teach vocabulary.
  - Processed **100% locally on your device** via an embedded TensorFlow Lite model.
  - **No camera photos or video frames are uploaded, stored, or sent to any server.**
- **AI Conversation:**
  - Text prompts sent to the AI tutor are processed securely through Firebase AI Logic (Google Gemini API) to generate language learning responses.

---

### 2. Device Permissions
- **CAMERA:** Real-time object recognition (processed on-device only).
- **RECORD_AUDIO:** Voice input for AI conversation and pronunciation practice.
- **POST_NOTIFICATIONS & SCHEDULE_EXACT_ALARM:** Daily study reminders and streak alerts at times you set.
- **INTERNET & ACCESS_NETWORK_STATE:** Account authentication, cloud sync, dictionary lookup, and offline detection.
- *You can grant or revoke any permission anytime in your device's Settings.*

---

### 3. How We Use Your Data
- Provide lessons, SRS reviews, handwriting recognition, and quiz grading.
- Power interactive conversations with the AI tutor.
- Synchronize your study progress across devices.
- Deliver scheduled study reminders.
- **We do NOT sell, rent, or trade your personal data to advertisers or third parties.**

---

### 4. Third-Party Services
We use trusted third-party services that may process data under their own privacy policies:
- **Google Firebase:** Authentication, Cloud Firestore (database), Cloud Messaging (FCM), and Firebase AI Logic.
- **Google Sign-In:** One-tap secure login.
- **Google ML Kit:** On-device Japanese handwriting recognition.
- **Cloudinary:** Secure hosting for profile avatar images.
- **Jisho API:** Japanese dictionary word lookup.
- **Unity Technologies:** 3D learning components.

---

### 5. Data Security & Storage
- All network communications are encrypted via **HTTPS/TLS**.
- Passwords are encrypted and managed securely by Google Firebase.
- Firestore security rules ensure you can only access your own data.

---

### 6. Account & Data Deletion
- You have the right to delete your account and all associated personal data at any time.
- **How to delete:**
  - Delete your account directly in the app's Profile settings, OR
  - Email us at **[YOUR_EMAIL_HERE, e.g., contact.plat@gmail.com]** with the subject *"Account Deletion Request"*.
- Your account, profile, and all synced data will be permanently removed within 30 days.

---

### 7. Children's Privacy
- Nihonlish is an educational app for general audiences.
- We do not knowingly collect personal data from children under 13 without parental consent.

---

### 8. Contact Us
For any privacy questions or data deletion requests, please contact:
- **App Name:** Nihonlish
- **Developer:** Nihonlish Team
- **Email:** [YOUR_EMAIL_HERE, e.g., contact.plat@gmail.com]
