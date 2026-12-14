# Security Policy

## Supported versions

Security fixes go into the **latest release**. Please update before reporting, in case the problem is already fixed.

| Version | Supported |
|---------|-----------|
| Latest release (see [Releases](https://github.com/trebronwayne/bluebird/releases)) | Yes |
| Older releases | No |

## Reporting a vulnerability

Please **do not open a public issue** for a security problem.

Use either of these private routes:

1. **GitHub private reporting:** open the repository's **Security** tab and choose **Report a vulnerability**.
2. **Email:** trebronwayne@gmail.com with the subject `[SECURITY] Bluebird - short description`.

Please include:

- What the problem is and where it is (screen, file or component)
- Steps to reproduce it, and the Bluebird version, Android version and device
- The impact you expect
- A suggested fix, if you have one (optional)

You can expect an acknowledgement within **72 hours** and a first assessment within **7 days**. Bluebird is maintained by one person, so these are targets rather than guarantees. For confirmed critical issues, the aim is a fix in the next release, and you will be credited in the release notes unless you prefer not to be.

Please give us reasonable time to fix a problem before you disclose it publicly.

## Scope

In scope:

- Exposure of user data to other apps
- Permission or privilege escalation
- Path traversal or unsafe file access, including FileProvider and the BPK app installer
- Unsafe handling of intents, deep links and shared files
- JavaScript-to-native bridge abuse in the built-in browser, web apps and `.bpk` apps
- Anything in the build or release process that could let tampered code reach users

Out of scope:

- Problems that need physical access to an unlocked device
- Vulnerabilities in third-party libraries (please report these upstream)
- Android operating-system vulnerabilities
- Behaviour that the user has explicitly granted a permission for, such as File Explorer working with files after "All files access" is allowed

## What Bluebird stores and sends

- **Stored on the device only:** preferences (name, theme, wallpaper paths, pinned apps, desktop shortcuts, Recycle Bin records), the last crash report, and files you create in the built-in apps. Preferences are kept in Android's `SharedPreferences` and are not encrypted.
- **Not sent anywhere:** Bluebird has no account, analytics, advertising or crash-reporting service, and it does not upload usage data. A crash report is written to a local file and is emailed only if the user chooses to send it.
- **Network:** the built-in browser, the Bluebird Store page and web apps use the network. Bluebird itself makes no background requests.

## Permissions

The full list, and why each is needed, is in the permissions table of [BUILDING.md](BUILDING.md#permissions). Bluebird has no location, camera, microphone, contacts, SMS or call-log permission.

See also the [Privacy Policy](PRIVACY_POLICY.md).
