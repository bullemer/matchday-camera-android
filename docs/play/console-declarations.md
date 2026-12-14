# Matchday Camera – Play Console declarations

Answers for the "App content" section. Keep in step with PRIVACY.md and the manifest.

## Data safety

- **Does your app collect or share any of the required user data types?** No.
  - Reasoning: nothing reaches the developer. Video, audio, stream keys and cloud keys go only to
    destinations the user configures (their own platform account, their own laptop, their own
    bucket, their own camera). Google's definition: data sent off the device *to a destination
    chosen by the user* that the developer cannot access is not "collected".
  - Device identifiers: the app creates a random installation ID and, for a chosen Chameleon,
    an ID derived from its Bluetooth address. Both are sent only to the user's own Matchday
    Control Center while the dashboard link is on (a destination the user configures); the
    developer never receives them, so "Device or other IDs" is not collected either.
  - Crash reports: kept on the device; sending is a user-initiated GitHub issue in the browser
    (user reviews the text) – not collected by the app.
- Encrypted in transit: n/a (no collection). Account creation: none. Data deletion: n/a.

## Privacy policy

https://github.com/bullemer/matchday-camera-android/blob/main/PRIVACY.md (public).

## App access

All functions available without login. Reviewer note:

```
No account or login. The XbotGo Falcon and Chameleon screens need that hardware; without it the
Phone camera screen shows the full streaming flow: Start screen → Phone camera → Send to "Record
only" (records to the gallery, no stream key needed) or YouTube with any test stream key.
```

## Ads

No ads.

## Content rating (IARC questionnaire)

Category: "All other app types" (utility / tools). Violence, sexuality, language, controlled
substances, gambling: none. User interaction: no in-app chat or user-to-user content; the app
streams the user's own camera to platforms the user chooses (the platforms handle sharing) –
answer "Does the app allow users to interact or exchange content?" **No** (no in-app exchange).
Shares location: No. Digital purchases: No. Expected rating: Everyone / PEGI 3 / USK 0.

## Target audience

18+ and 13–17 (coaches, parents, club volunteers). Not designed for children; no child-directed
content.

## Location permission

Foreground only (no ACCESS_BACKGROUND_LOCATION) → no location declaration form. In-app reason:
Android shows the Wi-Fi network name only with location access; used to recognise the Falcon
hotspot (and BLE scan on Android 8–11).

## Foreground service types (Android 14+ declaration, one short video each)

| Type | Feature | User-visible trigger | Video shows |
|---|---|---|---|
| camera | Live stream / recording from the phone camera keeps running with the screen off or another app on top | Phone camera screen → Go live (or Record only) | start stream, press Home, notification "Streaming …" stays, return, stop |
| microphone | Sound for the same stream; also the phone microphone mixed into the Falcon relay | same as camera; Falcon screen → Sound: phone microphone → Go live | as above with the mic chooser |
| connectedDevice | Forwarding the stream of a connected XbotGo Falcon camera (Wi-Fi) while the screen is off | Falcon screen → Sent by: This phone → Go live | Falcon connected, go live, Home, notification, back, stop |
| dataSync | Uploading finished recording pieces to the user's own cloud bucket (WorkManager long-running) | Cloud recording on → record → upload continues after leaving the app | record 1 min, stop, Home, "Uploading …" notification until done |

Videos: recorded 2026-12-12 on the S25U with 1.0.0 (kept outside the repo; camera and microphone share one clip; private notifications, picture, SSID and Falcon id blurred). Upload unlisted to
YouTube, paste the links. No stream keys, SSIDs or Falcon ids visible.

## Other

- Government app: No. Financial features: No. Health: No. News: No.
- Uses Bluetooth for: connecting the Chameleon gimbal and finding a Falcon (BLUETOOTH_SCAN
  neverForLocation).
