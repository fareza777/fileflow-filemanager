# FileFlow — Privacy Policy

**Last updated: 27 October 2026**

FileFlow is a file manager for Android. This policy explains, in plain language,
what the app does and does not do with your information.

## The short version

FileFlow does not collect your data. There is no account, no developer backend,
and no analytics. Files are processed on your device, and nothing is sent to us.
Network connections happen only for features you choose to use: ads, optional
model downloads, remote storage you configure, and the local transfer server you
start.

## What FileFlow accesses

**Files and folders on your device.** FileFlow asks for "All files access"
(MANAGE_EXTERNAL_STORAGE) because that permission is the only way Android allows
a file manager to do its job. It is used exclusively to:

- list, open, copy, move, rename and delete files **you** choose;
- read file names, sizes, dates and — on your device — contents, to build search
  indexes, read documents and photos, find duplicates and junk, inspect file
  types, remove metadata, and keep versions;
- run the Auto Rules and folder syncs you created, on the schedule you set.

**Photos.** Photo search reads text and image labels on the device. The optional
meaning search uses a model you download on request; it runs on the device and
its vectors stay in the app's private database. Photos are not uploaded.

**What is read for indexing.** Name search stores a row per file. Content search
stores the extracted text of readable documents, including PDFs, and the small
vectors used to find similar documents. Photo search stores recognised text,
labels and — only if you download the optional model — photo vectors. All of it
is local and can be rebuilt or deleted.

**Storage statistics.** Used to show how much space is free and what is using it.

## Network connections

FileFlow is offline-first: browsing, rules, cleanup and local file operations
never need a connection. The app uses the network only for:

- **Ads** — Google AdMob, described below.
- **Model downloads you start** — the optional MobileCLIP model and tokenizer
  files come from Hugging Face, and ML Kit's on-device text and label models are
  fetched by Google Play Services the first time those features are used. These
  are ordinary HTTPS downloads; no file, photo or personal data is included.
- **Remote storage you configure** — if you add WebDAV, S3, SFTP or SMB, files
  you choose travel to that server using the credentials you enter. The
  developer never sees them, and the credentials are encrypted with a key in
  the device's keystore, where the device provides one.
- **Transfer to PC** — while you run the server, devices on your local network
  with the link or QR code can browse, download and upload. It runs only while
  you start it, and stops when you stop it.

There is no FileFlow cloud and no developer server. Nothing is sent to us.

## What FileFlow does not do

- No account, sign-up, or login.
- No analytics, crash reporting, or telemetry of any kind.
- No advertising identifiers used by us — see the Advertising section below.
- No developer backend, and no upload to the developer.
- No access to your contacts, camera, microphone, location, or calendar. The
  transfer screen displays a QR code; it does not use the camera to scan one.

## Where your data lives

Everything FileFlow remembers — your rules, rule history, trash index, settings,
search indexes, photo vectors, version store, sync jobs and remote credentials —
is stored in a private database or private folder inside the app on your device.
Uninstalling the app removes it. You can clear rule history at any time from
Rules → History, delete the downloaded model from photo search, and delete
stored versions from the Versions screen.

Files you delete go to **FileFlow Trash**, a hidden `.fileflow/trash` folder on
your own storage. They are removed permanently after the retention period you
choose in Settings (30 days by default), or immediately if you empty the trash.
Because the trash sits on your storage rather than in the app's private folder,
empty it before uninstalling if you want those files gone.

## Advertising

FileFlow shows a small banner ad on the Home, Tools and Settings screens. Ads
never appear in the file browser, search results, rule previews, or anywhere you
are working with files.

Ads are served by **Google AdMob**. To serve ads, Google may collect and process
data as described in Google's own privacy policy
(https://policies.google.com/technologies/partner-sites), including a device
advertising identifier and coarse, IP-derived location. FileFlow itself does not
receive or store any of this data.

Where required by law (for example in the EEA and the UK), FileFlow asks for your
consent through Google's User Messaging Platform **before** any ad is requested.
If you decline, no ads are requested at all. You can change your choice at any
time from the device's Ad settings.

## Permissions and why each one exists

| Permission | Why |
| --- | --- |
| All files access (`MANAGE_EXTERNAL_STORAGE`) | Required to browse and organise files outside the app's own folder — the core function of a file manager. |
| `READ_EXTERNAL_STORAGE` (maxSdk 32) / `WRITE_EXTERNAL_STORAGE` (maxSdk 29) | The same access on Android 12L and older. |
| `POST_NOTIFICATIONS` | Optional. Reports that a scheduled rule finished, the transfer server is running, or a model download or photo-reading pass is in progress. |
| `RECEIVE_BOOT_COMPLETED` | Re-arms your scheduled rules and folder syncs after the device restarts. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | Keeps the transfer server, model download and photo reading running while the app is not on screen. |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Ads, remote storage you configure, the local transfer server, and model downloads you start. |
| `AD_ID` | Used only by Google AdMob. |

## Children

FileFlow is a general-purpose utility and is not directed at children. It does
not knowingly collect information from anyone, including children.

## Changes

If this policy changes, the new version will be published at this address and
the "last updated" date above will change.

## Contact

Questions about this policy: **fajar@example.com** *(replace with your real
support address before publishing)*.
