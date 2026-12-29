# Google account link and backup

Analysis and plan for r2.1. Nothing here is built yet. The rules are in [REQUIREMENTS.md](REQUIREMENTS.md)
(BACKUP-01 to 03 and PRIV-02), the progress in [PLAN.md](PLAN.md).

## What the user gets

| | Not linked (default) | Linked |
|---|---|---|
| Blocking calls | Works | Works, also when offline |
| Copy on the phone | Encrypted | Encrypted, unchanged |
| Copy in Google | None | Backup in the user's own Google Drive |
| New phone or reinstall | Rules are lost | Rules can be restored |

- Linking is optional and only for backup.
- Solace never sees or stores the Google password. Google shows its own window.
- There is no Solace server. The developer cannot open anyone's backup.
- A backup holds rules, settings and regions. It never holds call history or contacts.

## How it works

1. In Settings, the user taps **Link Google account**, reads what is saved and where, and agrees in Google's window.
2. Google gives the app short-lived access to one place only: Solace's own hidden folder in that Drive.
3. Solace encrypts the configuration on the phone and uploads it.
4. On another phone, the user links the same account, sees what is in the backup, and confirms the restore.
5. **Unlink** stops backups and removes the access. **Delete backups** removes the files. They are separate buttons.

| Part | Choice | Why |
|---|---|---|
| Access | `AuthorizationClient` with the scope `drive.appdata` | Google's recommended way. The scope is non-sensitive and cannot see the user's other files |
| Sign-in | No separate sign-in step at first | Access to Drive is enough. Google treats sign-in and access as separate steps |
| Access tokens | Never saved or logged by Solace | Google Play services keeps them; they last about an hour |
| Same account only | The hidden folder belongs to one account | Another account cannot see the backup |

## What changes for the app

- **Internet permission.** Uploading to Drive needs it. Android does not ask the user, but Solace can no longer say it
  has no internet access. Only the backup code may use it, and a test must prove that nothing is sent before linking.
- **Google Cloud project.** It needs a consent screen, basic verification, and the fingerprints of both the Google Play
  signing key and the upload key.
- **Texts.** The privacy policy, the store text ("No account"), COMPLIANCE.md and the Data safety answers must change
  before release.
- **Account deletion.** Solace creates no account of its own, so Google Play's deletion rule probably does not apply.
  Confirm this. Deleting backups inside the app is planned either way.

## Encryption: the main decision

A Google account proves who the user is. It does not give the app a secret key, and the phone's own key cannot leave
the phone.

| Option | Who can open the backup | If the user forgets |
|---|---|---|
| **A. No password.** The key is kept in the same hidden folder | Anyone who controls the Google account, and Google in principle | Nothing to forget |
| **B. Backup password.** The key is made from it | Only someone with the account and the password | The backup cannot be opened |

Recommended: A by default, with B as an option, explained in one plain sentence. With A, the app must not claim that
only the user can open the backup.

## Alternative without internet access

Save an encrypted, password-protected file through Android's file picker, where the user can choose Google Drive. It
needs no account link and no internet permission, but the user has to save and restore by hand. It is a good fallback if
the internet permission is not wanted.

## Build steps

1. **Trial:** link, upload, read back and unlink with a test account. Answer the open points below.
2. **Backup format:** version number, encryption and damage check, with unit tests.
3. **Link and back up:** Settings section, "Back up now", automatic backup after changes, last backup time, unlink, delete.
4. **Restore:** preview, confirm, replace everything at once, and keep the previous configuration to go back to.
5. **Failure tests:** offline, Drive full, access removed, wrong account, damaged or newer backup. Blocking must keep working.
6. **Texts and review:** privacy policy, store text, Data safety, Google verification.

## Open points

- Does removing access also delete the hidden folder? Google's pages say it goes when the app is removed from the
  user's Drive, but not what happens when access alone is removed.
- Do backups to the user's own Drive count as "collected" in Data safety? Google's pages do not settle it. When in
  doubt, declare it.
- BACKUP-03 asks before each removal of the oldest of five backups. That does not fit automatic backups. Suggested:
  explain it once when linking, then remove the oldest without asking.

## Sources (read on 29 December 2026)

- [App data folder in Google Drive](https://developers.google.com/workspace/drive/api/guides/appdata)
- [Drive scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth)
- [Access to Google user data on Android](https://developer.android.com/identity/authorization)
- [Google Play account deletion](https://support.google.com/googleplay/android-developer/answer/13327111)
- [Google Play Data safety](https://support.google.com/googleplay/android-developer/answer/10787469)
