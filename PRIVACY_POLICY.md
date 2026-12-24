# Bluebird Privacy Policy

**Effective date:** 4 December 2026
**Last updated:** 24 December 2026

This Privacy Policy explains what information the Bluebird launcher application ("**Bluebird**", the "**App**") collects, how it is used, who receives it, and the choices available to you. "**We**", "**us**" and "**our**" refer to the Bluebird project maintainers (see [Section 14](#14-contact-us)).

Bluebird is open source. The statements in this policy describe the behaviour of the published source code, which you are free to inspect at <https://github.com/trebronwayne/bluebird>.

**Two editions.** Bluebird is built in two editions from the same source code (see [EDITIONS.md](EDITIONS.md)). The **foss edition** (F-Droid, IzzyOnDroid, GitHub) contains no analytics, tracking or crash-upload code at all. The **Uptodown edition** can send anonymous crash reports to Google Firebase usage statistics and update checks (**all on by default, and you can turn them off**), and it delivers your feedback when you send it. Everything in this policy applies to both editions, except where Section 3.7 says it applies to the Uptodown edition only. The summary below is for the foss edition.

---

## 1. Summary

| Topic | What you should know |
|---|---|
| **Account** | Bluebird does not require you to create an account or sign in. |
| **Advertising** | Bluebird does not include advertising SDKs and does not sell personal data. |
| **Stays on your device** | Your settings, layout, files, installed BPK apps and their data, and app logs are stored locally on your device. |
| **Analytics and tracking** | None. Bluebird has **no analytics, no tracking, no advertising and no crash-reporting service**, and it makes no network request to report anything about you. |
| **Crashes** | If Bluebird crashes, the details are saved **only on your device**. You may then choose to email them to the developer (Section 3.1). |
| **Feedback** | Only if you choose to send feedback, Bluebird opens a draft in **your own email app**. Nothing is sent until you press Send there (Section 3.3). |
| **Optional network features** | The built-in browser, the Bluebird Store and web or BPK apps you install contact third-party services (Section 3.4). |
| **BPK apps** | Packages you install are made by third parties. Bluebird asks for your permission before an app uses a sensitive capability (Section 5). |

---

## 2. Information that stays on your device

Bluebird stores the following **locally**. We do not receive it.

- **Preferences and layout:** theme, window and taskbar settings, pinned items, widget choices, and similar settings.
- **Bluebird Storage:** the folder structure Bluebird creates for installed apps, the package registry, cached copies of installed packages (used for reinstalling), and the permission decisions you make for each app.
- **App data and logs:** data that a BPK app saves in its own storage area, and diagnostic logs written on your device for apps that have the logging capability.
- **Store profile:** if you use the Bluebird Store, a random profile identifier, the interests you tick, the Store's interest scores (built from the apps you view, search for or install, and fading over weeks), apps you mark "Not interested", and which apps were recently shown. These are kept only on your device and are never uploaded. You can turn personalisation off, reset it, or clear it from the Store's account panel.
- **Files and media:** where you grant file or media access, Bluebird reads or lists files on your device in order to show them to you (for example in the file explorer, media player or app pickers). File contents are not uploaded by Bluebird.

You can remove this data by clearing the App's storage in Android settings or by uninstalling the App.

---

## 3. Information that may leave your device

### 3.1 Crash reports (stored on your device, sent only if you choose)

Bluebird contains **no analytics or crash-reporting service** and does not upload crash information. If Bluebird crashes, it saves a short text report **in its own storage on your device**: the time, the app version, your Android version, the device manufacturer and model, the technical error (stack trace) and a few recent internal activity notes (for example "a menu was opened"). The next time Bluebird starts it shows a window saying that Bluebird crashed, and lets you **email the report to the developer** or copy it. You can read the whole report in that window first. You can open the last report again in Settings → Privacy & security. It is deleted when you clear the App's storage or uninstall the App.

### 3.2 Updates

Bluebird **never checks for updates**, in the background or otherwise, and does not contact any server for that purpose. Update it through the app store you installed it from (for example F-Droid or IzzyOnDroid) or by downloading a new version from the GitHub releases page yourself. The only update-related requests are those described in Section 3.4 for the Store and for BPK apps.

### 3.3 Feedback you send

If you use **Send feedback** (or the optional rating pop-up), Bluebird opens **your email app** with a draft addressed to the developer. The draft contains the message you wrote, the category you chose, the **App version**, **device manufacturer and model** and **Android version**. Bluebird does not send the email: **nothing leaves your device unless you press Send in your email app**, and you can edit or delete anything first. If you send it, the developer receives your message and your email address (as the sender), and your email provider handles the message under its own terms. **Please do not include sensitive personal information in your feedback.**

### 3.4 Optional network features

Some features contact third-party services directly from your device. Each of these services will necessarily receive your **IP address** and standard request information.

| Feature | Service | Data sent |
|---|---|---|
| BPK app updates | GitHub or an HTTPS feed configured for an app | A standard request, made only for BPK apps that declare an update feed; package updates are verified by SHA-256 hash. |
| Bluebird Store | GitHub (raw.githubusercontent.com), or a catalog address you configure in the Store | A standard request for the catalog, images and any package you choose to download. **No profile, interests, history or device information is included.** |

If you do not use a feature, or do not grant the related permission, the corresponding request is not made.

### 3.5 BPK apps

A **BPK app** is a package created by a third party and installed into Bluebird. Bluebird runs it in a sandbox and gives it access only to the capabilities you allow (Section 5). A BPK app that you allow to use the Internet may send information to its own servers; **we do not control and are not responsible for the privacy practices of BPK apps.** Review the publisher's own privacy policy before granting access.


### 3.6 The Bluebird Store

The Bluebird Store lets you browse and download BPK apps. To do so it downloads a public **catalog** (a list of apps with descriptions, icons and screenshots) and, when you tap **Get**, the package file. These requests go to GitHub (or to a catalog address you choose in the Store's settings) and reveal your IP address, as any web request does.

**Recommendations are computed on your device.** The Store orders its shelves using your Store profile (Section 2) together with which Bluebird apps you have installed and how often you open them. This information is **not sent** to us, to GitHub or to anyone else, and the catalog request is identical for every user. Turning off *Recommendations for you* shows everyone the same neutral list and stops the Store from learning.

**Integrity checks.** A downloaded package is accepted only if its SHA-256 hash and the app identifier inside it match the catalog. This confirms the file is the one the catalog describes; it is not a guarantee that the app is safe (see the Terms and Conditions).

### 3.7 Uptodown edition only: analytics, crash reports, update check and feedback

The Uptodown edition includes Google Firebase (Analytics, Crashlytics, Remote Config and Firestore), operated by Google. **Crash reports, usage statistics and the daily update check are on by default and you can turn them off.** The first start shows a notice about these defaults, and you can change each switch at any time in Settings → Privacy & security. Until you turn a switch off, usage statistics and crash reports are sent and updates are checked, starting from the first launch. The foss edition has none of this.

- **Usage statistics (Firebase Analytics), on by default.** Which built-in Bluebird features are opened, when setup is completed, your Display size and theme choices, and standard fields Firebase adds (device model, Android version, country, language and an anonymous app-instance identifier). We do not send your files, contacts, photos, messages, the names of apps you have installed, or advertising identifiers, and ad personalisation is disabled. Turning the switch off stops collection and deletes the data Firebase kept on your device. The complete list of events is in [EDITIONS.md](EDITIONS.md).
- **Crash reports (Firebase Crashlytics), on by default.** The technical error, app version, device model and Android version, and a few recent internal activity notes.
- **Update check (Firebase Remote Config).** Asks for the newest version number, release notes and download link. A check you start yourself in Settings is your own request. The daily background check is on by default. When a newer version is found, Bluebird shows a prompt where you can download it or be reminded later.
- **Feedback (Firebase Firestore).** When you press Send, your message, the category, your email address if you typed one, the app version and your device model and Android version are stored in the developer's Firebase project, and used only to read and answer feedback.

Google processes this data under its own terms and privacy policy. To stop this, turn the switches off in Settings; to ask about data already stored, contact us (Section 14).

---

## 4. Device permissions used by Bluebird

| Permission | Why it is used |
|---|---|
| All-files access / storage and media access | To browse, open and manage files and show your photos, video and audio in Bluebird's file explorer, gallery and media features. |
| Internet and network state | For the optional network features in Section 3.4, the browser and web apps, and BPK apps you allow to go online. |
| Notifications and foreground service (media playback) | To show notifications and keep media playing while the App is in the background. |
| Query installed apps | To list and launch the apps installed on your device in the launcher. |
| Modify system settings (optional) | Only when you or an app you allow changes screen brightness. |
| Window/status-bar controls | To provide launcher and window-management features. |

You can review or revoke permissions at any time in Android settings. Some features will stop working without them.

---

## 5. Permissions for BPK apps

Bluebird applies a permission model to BPK apps. A package may declare the capabilities it intends to use (for example: save its own data, connect to the Internet, open files you choose). When an app first needs a capability you have not yet decided on, Bluebird shows a **permission prompt** and the app receives the capability only if you choose **Allow**. If you choose **Don't allow** twice, the app can no longer show the prompt for that capability. You can change any decision at any time in Bluebird's settings for BPK apps. Capabilities that were not allowed are denied.

---

## 6. How we use information

We use the information described above to: operate the App and its optional features; diagnose and fix defects and crashes that you choose to report; respond to feedback and support requests; maintain the security and integrity of the App; and comply with legal obligations. We do not measure how you use the App.

## 7. Legal bases

Where data protection law (such as the GDPR or UK GDPR) requires a legal basis, we rely on: **legitimate interests** in maintaining and improving the App and keeping it secure; **consent** where you choose to act (emailing feedback or a crash report, enabling an optional widget); and **legal obligation** where applicable. Where we rely on consent, you may withdraw it at any time as described in Section 10.

## 8. Sharing of information

We do **not** sell your personal data. We share information only with:

- **Nobody on our behalf:** the App has no service providers or analytics partners, and we receive nothing from the App unless you email it to us;
- **Third-party services you choose to use** through the features in Section 3.4, which receive data directly from your device under their own policies; and
- **Authorities or other parties** where required by law, to protect rights, safety or security, or in connection with a lawful request.

## 9. Retention

- **On-device data** remains until you delete it, clear the App's storage or uninstall the App.
- **Crash reports** stay on your device until you clear the App's storage or uninstall the App. A report you email to us is kept only as long as it is useful for fixing the problem.
- **Feedback** you email to us is retained for as long as it is useful for improving Bluebird, then deleted.

## 10. Your choices and rights

- **Crash reports:** there is nothing to turn off, because nothing is collected. Delete the stored report by clearing the App's storage.
- **Revoke device permissions:** Android settings → Apps → Bluebird → Permissions.
- **Control BPK app capabilities:** Bluebird settings for BPK apps.
- **Delete local data:** clear storage or uninstall.
- **Access, correction, deletion, objection, restriction and portability:** depending on where you live, you may have rights over personal data we hold about you (for example the email address you used to send us feedback). Contact us (Section 14) and tell us the email address and approximate date of your message so that we can locate it. We will respond within the time required by applicable law.
- **Complaints:** you may lodge a complaint with your local data protection authority.

Applicable laws may include, depending on your location, the GDPR/UK GDPR, the California Consumer Privacy Act, and Uganda's Data Protection and Privacy Act, 2019. We do not discriminate against anyone who exercises their privacy rights.

## 11. Security

We use reasonable technical and organisational measures to protect information, including HTTPS for network requests, a sandboxed runtime for BPK apps, path-validated package extraction and SHA-256 verification of downloaded updates. No method of transmission or storage is completely secure, and we cannot guarantee absolute security. To report a vulnerability, see `SECURITY.md` in the repository.

## 12. Children

Bluebird is not directed to children under 13 (or under 16 in the European Economic Area, or the minimum age set by local law). We do not knowingly collect personal data from children. If you believe a child has emailed personal data to us, contact us and we will delete it.

## 13. International transfers and changes to this policy

The third-party services in Section 3.4 and your own email provider may process data in countries other than your own, which may have different data protection laws.

We may update this policy. Material changes will be published in the repository and, where appropriate, in the App, and the "Last updated" date above will change. Continued use after an update means you accept the revised policy.

## 14. Contact us

For privacy questions or requests:

- **Email:** trebronwayne@gmail.com
- **Project page and issues:** <https://github.com/trebronwayne/bluebird/issues>
- **Responsible party:** [Insert legal name or organisation and postal address]
