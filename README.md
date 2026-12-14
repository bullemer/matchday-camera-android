<p align="center">
  <img src="docs/icon.png" width="120" alt="Matchday Camera icon">
</p>

<h1 align="center">Matchday Camera</h1>

<p align="center">
  An Android app for streaming and recording amateur sports with the phone camera or XbotGo cameras:<br>
  the <b>XbotGo Chameleon</b> gimbal tracks while your phone streams, or the <b>XbotGo Falcon</b> films<br>
  and streams itself or through your phone: to <b>YouTube, Facebook, Twitch</b>, the
  Matchday Control Center or your own server<br>
  (SRT, RTMP, RTSP), with <b>recording to the phone</b> or to <b>your own cloud storage</b>.
</p>

<p align="center">
  <a href="https://github.com/bullemer/matchday-camera-android/releases/latest"><img src="https://img.shields.io/github/v/release/bullemer/matchday-camera-android?label=download%20APK" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license"></a>
</p>

> **Formerly "Chamelcon"** (and before that "Chameleon Stream"). Renamed to Matchday Camera
> in 1.0 as part of Matchday ([matchcam.tv](https://matchcam.tv)), next to the Matchday Control Center.

> **Unofficial.** Works with XbotGo Chameleon and XbotGo Falcon, but is not affiliated with,
> endorsed by or sponsored by XbotGo. XbotGo, Chameleon and Falcon are trademarks of their
> respective owners. Use it at your own risk; XbotGo support may not cover problems caused by
> third-party apps.

## Join the beta: testers wanted

Matchday Camera is on its way into the Google Play Store. Before Google releases it, at least
**12 people have to test it for 14 days**. A phone with Android 8 or newer is enough; a
Chameleon or Falcon is welcome but not needed.

1. Send the e-mail address of your Google account (the one your Play Store uses) to
   **contact@navisense.de** with the subject "Matchday tester". If you saw the call in a
   Facebook group, a message to the author of that post works just as well.
2. You get a link back. Open it on your phone, tap **Become a tester** and install the app
   from Google Play.
3. Please stay signed up for the full 14 days and open the app a few times. A short recording
   is a good first try: **Record only** needs no stream key.

Tell us what did not work or was confusing in the
[issues](https://github.com/bullemer/matchday-camera-android/issues), by e-mail or on Facebook. If you
installed the APK from GitHub before, you may have to uninstall it first: the Play version can
carry a different signature. Your e-mail address is used only for the tester list in the Play
Console.

<p align="center">
  <img src="docs/screenshots/falcon-self-stream.png" width="32%" alt="Falcon screen: Send to YouTube with the stream key, sent by the Falcon itself">
  <img src="docs/screenshots/falcon-score.png" width="32%" alt="Falcon screen: preview with the Falcon's scoreboard, Score tab with the match clock">
  <img src="docs/screenshots/falcon-aim-highlights.png" width="32%" alt="Falcon screen: SD recording with two highlight marks, aim buttons in the Camera tab">
</p>
<p align="center">
  <img src="docs/screenshots/start-screen.png" width="32%" alt="Start screen: choose Chameleon gimbal, XbotGo Falcon or phone camera">
  <img src="docs/screenshots/phone-camera-youtube.png" width="32%" alt="Phone camera screen: Send to YouTube with the stream key field">
</p>
<p align="center"><sub>Network names, ids and key endings in the screenshots are placeholders; the camera picture is blurred.</sub></p>

---

## New in 0.24

- **Heat warning for the Falcon**: when the Falcon reports that its chip or battery is too hot
  (or the battery too cold), the Falcon screen shows a red banner and the phone a notification;
  both go away when the Falcon reports normal again. The Falcon sends warnings only, no
  temperature values. See [Features (XbotGo Falcon)](#features-xbotgo-falcon).

## New in 1.0.1

- **The Control Center recognises this phone and its Chameleon**: the phone sends a random
  installation ID, and in Chameleon mode an ID derived from the gimbal, to your own Control
  Center, so a camera slot stays bound to the same device. See [PRIVACY.md](PRIVACY.md).
- **Chameleon remembered**: the gimbal you connected is used again; with several Chameleons
  nearby the app asks which one. Hold **Connect gimbal** while disconnected to forget it.

## New in 1.0.0

- **Finds the Matchday Control Center by itself**: on the Live tab the phone discovers a Control
  Center on the same Wi-Fi (mDNS) and fills in its address; it tells you when one answers, and
  when none is found. See [Features (Chameleon and phone camera)](#features-chameleon-and-phone-camera).
- **Falcon calibration**: the setup tab shows the gimbal centring state and a button to re-centre
  the camera, plus a lens/stitching card with the Falcon's identity. See
  [Features (XbotGo Falcon)](#features-xbotgo-falcon).

## New in 0.23.1 (fixes)

- The Falcon's SD card status no longer freezes after formatting the card.
- Cloud recording: an upload the bucket refuses for good is cancelled instead of left in the
  bucket; an interrupted upload resumes reliably; a picture format change during recording can
  no longer leave an unplayable piece; a briefly unreadable storage key no longer switches
  uploading off until the app restarts.
- The microphone list no longer crashes on Android 8; a Falcon stream that cannot start says why
  instead of closing the app.

## New in 0.23

- **The Falcon streams by itself**: under Live → Sent by, choose "The Falcon itself". The Falcon
  sends straight to YouTube, Facebook, Twitch, Matchday Control Center or any rtmp(s):// address
  (1080p or 720p, with its scoreboard and its own sound); the phone can then be closed. Opening
  the app again shows the running stream and stops it. See [Features (XbotGo Falcon)](#features-xbotgo-falcon).

## New in 0.22

- **New layout**: the picture is always visible, whichever tab is open; one status line instead
  of a large header; settings grouped in tabs by topic. See [Screen layout](#screen-layout).
- **Send to** is one list (Matchday Control Center, YouTube, Facebook, Twitch, other URL, record
  only) with a labelled stream-key field, Paste, a ✓/⚠ check and a link to the platform's page.
- **Falcon scoreboard** in the picture: names, colours, scores, match clock, period, title. The
  Falcon draws it, so it is in the live stream and on the SD recording.
- **Falcon highlights**: ★ marks the moment during an SD recording; clips around the marks are
  saved to the phone's gallery straight from the card.
- **Falcon**: aim by hand, switch off from the app, and **Connect finds the Falcon without
  Bluetooth** (it names itself on the network).

## Screen layout

Every camera screen keeps the **picture on the left, always visible**, whichever tab is open.
Status and the main buttons sit right next to it; the settings are grouped in tabs.

| Screen | Next to the picture | Tabs |
|---|---|---|
| **Falcon** | one status line (connection, battery, sport mode, SD card), **Go live**, **● SD** (record on the card), **★** (mark a highlight), **Mute**, preview on/off | **Live**: send to, stream quality, sound, record to phone/cloud · **Camera**: sport mode, following, aim, zoom, rotation range, picture · **Score**: scoreboard in the picture · **SD card**: recording, quality, format, files, highlight clips · **Pitch** · **Setup**: Falcon address, hotspot, Wi-Fi, calibration, switch off, cloud bucket |
| **Chameleon / phone camera** | zoom buttons on the picture; at the bottom of the panel **Go live**, **Mute**, and (Chameleon) **Connect gimbal**, **Start tracking** | **Live**: send to, stream quality, sound, record · **Camera**: tripod/handheld, picture · **Gimbal** (Chameleon only): sport mode, auto zoom, range, speed, aim |

**Send to** is one list: Matchday Control Center (SRT), YouTube, Facebook, Twitch, another
RTMP/SRT address, or record only. For a platform the field below it is labelled with the
platform's name ("YouTube stream key"), has **Paste** and **Show**, says at once whether the key
is usable (✓ or ⚠), tells where to find the key and opens the platform's page (for example
**Open YouTube Studio**). The green button names where the picture goes ("Go live: YouTube").

## Why

The Chameleon does its player tracking on the device itself. The phone only has to tell it to
start and then point the camera. The official app records or streams to a fixed set of
platforms. Matchday Camera does one thing: **gimbal tracks, phone streams where you choose**:
YouTube, Facebook or Twitch with just a stream key, your own MediaMTX/OBS/vMix server, or a
production switcher over SRT.

The **Falcon** films on its own (two cameras, on-device tracking). Matchday Camera connects to it
over Wi-Fi, takes its live picture and forwards it **unchanged** to your own server, YouTube,
Facebook or Twitch, so the Falcon can be one camera in a multi-camera production or stream on
its own. The Falcon's own settings, its SD-card recording and its Wi-Fi are handled in the
same app, so the XbotGo app and an XbotGo account are not needed.

## Three ways to use it

The app starts with a choice:

| Choice | What films | What the phone does |
|---|---|---|
| **Chameleon gimbal** | the phone, on the Chameleon | streams; the gimbal tracks |
| **XbotGo Falcon** | the Falcon | controls it and forwards its stream |
| **Phone camera** | the phone, on a tripod or handheld | streams |

## Live platforms (all three ways)

Pick **YouTube**, **Facebook** or **Twitch** and paste the stream key from the platform's
dashboard. The app adds the platform's server and always uses the encrypted connection (RTMPS).

| Platform | Where the key is | Note |
|---|---|---|
| YouTube | YouTube Studio → Create → Go live → Stream | no limit set by the app |
| Facebook | Live video → Streaming software | up to 1080p and 6 Mbit/s |
| Twitch | Creator Dashboard → Settings → Stream | up to 1080p and 6 Mbit/s |
| Other | any `rtmp://`, `rtmps://` or `srt://` address | the phone-camera screens also take `rtsp://` |
| Record only | no key | nothing is sent live, see [Recording to the phone](#recording-to-the-phone-all-three-ways) and [Cloud recording](#cloud-recording-all-three-ways) |

- The app keeps the stream within the platform's limits: for Facebook and Twitch the Falcon is
  asked for at most 6 Mbit/s whatever quality is chosen, and the phone camera refuses more than 1080p.
- Keys are stored encrypted on the phone (Android Keystore) and shared by all screens: enter each once.
- The key never appears in the status line or the notification.
- One live destination at a time. To reach several platforms at once, send to
  [Matchday Control Center](https://github.com/bullemer/matchday-control-center) and restream from there.
- These platforms take H.264; H.265 stays an SRT option.

Signing in to a platform instead of pasting a key is planned, not built yet.

## Recording to the phone (all three ways)

Tick **Also record to the phone** on the streaming screen and what is sent is also saved on
the phone, in the same quality and without a second encoder. No account and no setup.

- **Where**: the phone's gallery, album **Matchday** (folder `Movies/Matchday`), named
  `Matchday_<date>_<time>_<mode>.mp4`. On Android 9 and older the files are in the app's own
  folder `Android/data/tv.matchday.camera/files/Movies/Recordings`.
- **Without going live**: choose "Record only (no live stream)" as the destination. With
  nothing ticked it records to the phone.
- **With a Falcon** the phone saves the Falcon's picture as it arrives. This is separate from
  the recording on the Falcon's own SD card.
- **Long recordings**: a new file starts every 30 minutes (`…_2.mp4`, `…_3.mp4`), so a
  recording that is cut short by an empty battery loses the last part only. A file appears in
  the gallery when it is complete.
- **Storage**: recording stops by itself when less than 500 MB are free. The line under the
  switch shows the free space. An hour at 1080p and 8 Mbit/s takes about 3.6 GB.
- Recording runs even when the live destination is unreachable, and together with cloud
  recording if both are ticked.

## Cloud recording (all three ways)

While a live stream runs, the app can also record it and upload it to **your own bucket**.

- **Storage**: anything S3-compatible: Amazon S3, Google Cloud Storage (HMAC key), Cloudflare R2,
  Backblaze B2, Wasabi, or your own MinIO/Garage server. **Save + test** checks the bucket.
- **Recording**: the stream itself is saved as MP4 pieces of 2 to 15 minutes, in the same quality,
  without a second encoder. Every piece plays on its own. Recording runs even when the live
  destination is unreachable.
- **Record only**: choose "Record only (no live stream)" as the destination to record without
  going live. It records to what is ticked (phone, cloud or both).
- **Upload**: during the stream, only on Wi-Fi, or after the stream. Uploads run in the background,
  survive an app restart and resume a piece where they stopped. An optional speed limit
  (1, 2 or 4 Mbit/s) applies while a stream runs, so the upload leaves room for the live picture.
- **Status where you film**: the streaming screens and the start screen show the running upload,
  what is waiting, and a warning when an upload fails.
- **Phone storage**: copies are deleted after upload unless you choose to keep them; kept copies
  can be removed with one button. Recording stops by itself when storage runs low.
- **Layout in the bucket**: `<folder>/<date>/<date_time_mode>/part-001.mp4`, `part-002.mp4`, …
- Access keys are stored encrypted on the phone. Use a key that may only write to that bucket.

Uploading during the stream shares the phone's upload with the live stream. On a weak
connection choose "after the stream" or "only on Wi-Fi".

## Sound: mute and microphone (all three ways)

- **Mute** is a button next to **Go live**: at the bottom of the panel (phone camera, Chameleon) or under the picture (Falcon). While it is on, the stream and the recordings on the phone and in the cloud carry silence; the picture goes on. The button turns red and reads **Sound OFF**, and the badge on the picture says so too. Mute is never saved: after a restart the app has sound again.
- **Microphone** lets you take the sound from something other than the built-in microphone: a headset on the cable, a USB microphone, or the USB receiver of a wireless one (clip-on microphones for reporters). The list shows what is connected right now; a microphone plugged in during a stream appears at once, and one that is pulled out falls back to Android's own choice. Bluetooth headsets are not offered: Android only gives them to apps in telephone quality.
- **With a Falcon** the sound normally comes from the Falcon's own microphone. Under **Live** you can choose a microphone of the phone instead, for example for commentary. The phone's sound replaces the Falcon's in the stream and in the recordings on the phone and in the cloud; it is a few tenths of a second ahead of the picture, because the Falcon's picture needs that long to arrive. The recording on the Falcon's SD card is made by the Falcon and always has its own sound.

## Features (Chameleon and phone camera)

- **On-device tracking control**: connect over Bluetooth, choose a sport mode, start or stop tracking.
  Football 11v11 is the default and verified. The other modes come from the official app's
  table, and the app shows whether the firmware accepts each one.
- **Rotation range and turning speed**: two sliders set how far the gimbal turns to the sides
  (60° to 150°) and how quickly it follows (20 % to 100 %). A smaller range keeps the camera on
  the pitch, a lower speed gives a calmer picture. Changes apply at once and are remembered.
- **Picture** (phone camera and Chameleon): **Brightness** makes the picture lighter or darker
  than the camera would choose (floodlights, bright sky); **Lock exposure** and **Lock white
  balance** freeze what the camera has set, so brightness and colours do not shift during a
  match. Brightness is remembered; the locks start open after every app start.
- **Frames per second**: 30, plus 50 or 60 where the phone's camera holds that rate at the
  chosen resolution. 50 and 60 send half as much data again.
- **Auto zoom**: the gimbal sends zoom targets, and the app glides the phone camera to them,
  as the official app does.
- **Manual aim**: hold-to-move pan/tilt buttons. A tilt you set during tracking is remembered
  and restored each time tracking starts.
- **Streaming** via [RootEncoder](https://github.com/pedroSG94/RootEncoder):
  - SRT (with AES passphrase), RTMP/RTMPS, RTSP; YouTube, Facebook and Twitch by stream key
  - H.264, or H.265 over SRT (about 40 % less bitrate)
  - 480p to 2160p at 30 fps (50 or 60 where the camera holds it), keyframe every second
- **Built for matchdays**:
  - runs as a foreground service, so streaming continues with the screen off
  - reconnects endlessly when the network or server drops
  - battery and thermal status shown in the app
- **Three camera modes**, each with its own resolution and camera slot:

  | Mode | Use |
  |---|---|
  | **Gimbal** | Chameleon tracks, auto zoom |
  | **Fixed** | tripod, ultra-wide on the whole pitch, framing remembered |
  | **Reporter** | handheld, free zoom, front/back camera switchable while live |

- **Optional dashboard link** (SRT mode): long-polls a control server for tally (ON AIR frame,
  badge, vibration), remote zoom, remote start/stop and stream settings. See [Remote control](#remote-control).

## Features (XbotGo Falcon)

Tested with Falcon firmware **6.2.1**. No XbotGo app or account needed.

- **Connection status** at a glance: connected or not, and how: via the Falcon's own hotspot,
  a shared Wi-Fi (router at the pitch) or the phone's hotspot. One **Connect** button finds the
  Falcon **without Bluetooth**: it searches the networks the phone is on (a few seconds), and
  every Falcon there names itself in its version answer (its id is worked out from its CPU
  serial, the same way the firmware names its hotspot). With several Falcons, or not the one
  used last time, the app asks which one. Only when no Falcon is on any shared network does the
  app ask for Bluetooth, to see whether one is nearby and offer to join its hotspot. Shows
  firmware, battery, sport mode, SD card and recording state.
- **Heat warning**: the Falcon watches its own chip and battery temperature but never sends the
  numbers, only warnings. The app shows them as a red banner on the Falcon screen and as a
  notification: chip over 115 °C (the Falcon then stops its SD recording and its own stream until
  it is switched off and on again), battery over 65 °C (same, until it has cooled down) and
  battery below 0 °C.
- **Falcon hotspot without the XbotGo app**: Setup shows the hotspot's name and password, and
  **Join Falcon hotspot** connects the app to it directly (Android 10+, Android asks once). Only
  Matchday Camera uses that connection; mobile data stays available for sending to the internet.
  After leaving the hotspot the app looks for the Falcon on the phone's normal Wi-Fi by itself.
- **Live preview** in the app, always on screen whichever tab is open, with a LIVE badge
  (and where it goes) and the SD recording time on it.
- **Sport mode**: the list comes from the Falcon.
- **Camera settings**, kept by the Falcon for each sport mode and not changeable while it
  records on its card:
  - rotation range, how far the Falcon turns (40° to 150°); the Falcon has no speed setting
  - follow the play on/off (off gives a fixed picture) and auto zoom on/off
  - zoom by hand: 1x, 2x, 3x and single steps
  - the time of day in the picture on/off (the XbotGo logo has no switch in the Falcon)
  - anti-flicker (automatic, 50 Hz, 60 Hz) and white balance lock
- **Recording on the Falcon's SD card**: record, pause, resume, stop, with the recorded time
  and the free space on the card.
  - quality (1080p, 2.7K, 4K, 1080p at 60 fps, as the sport mode allows) and format (H.265 or
    H.264); neither changes the live picture
  - a recording keeps to the pitch boundary when one is set under **Pitch**, and starts
    without one otherwise
  - if the Falcon refuses to record, the reason is shown: no card, card must be formatted,
    card full (under 1 GB free), battery too low, too hot, busy
  - a card the Falcon cannot use (red card symbol on its display) can be formatted from the
    app: **Format SD card …** on the SD card tab. This erases the card.
- **Scoreboard in the picture** (Score tab): team names, colours and scores, the match clock
  (start, stop, set, reset), the period (half, quarter, extra time …) and a title. The Falcon
  draws it into its own picture, so it is in the SD recording and in the live stream without
  any re-encoding on the phone. **+1** / **−** change a score at once.
- **Highlights**: **★** under the picture marks the moment while the Falcon records on its card
  (the button counts them). The SD card tab shows the marks of each recording; "Save highlight
  clips" copies 10 s before to 5 s after each mark into the phone's gallery (album Matchday),
  straight from the card over Wi-Fi, without downloading the whole recording.
- **Aim by hand** (Camera tab): ◀ ▲ ▼ ▶ turn the Falcon while held, like the XbotGo joystick.
- **Switch off** (Setup): switches the Falcon off; a recording on the card is saved first.
- **Calibration** (Setup): shows the gimbal's self-centring state and a **Re-centre the camera**
  button (the Falcon sweeps its motors to find their mechanical zero — give it room to move).
  The two fisheye lenses' own calibration (how they are stitched into one picture) is set once at
  the factory, is unique to each Falcon and is not sent over this connection, so it is shown for
  information only and cannot be changed from the app.
- **The Falcon streams by itself** (Live → Sent by → "The Falcon itself"): the Falcon sends
  RTMP/RTMPS straight to YouTube, Facebook, Twitch, Matchday Control Center (RTMP on port 1935)
  or any rtmp(s):// address, at 1080p (about 3 Mbit/s) or 720p (about 1.6 Mbit/s). The phone
  can then be closed or leave; opening the app again shows the running stream and stops it.
  The Falcon needs internet for this (a Wi-Fi with internet or a phone hotspot, not its own
  hotspot). Sound is the Falcon's microphone, the scoreboard is in the picture; recording on
  the phone or in the cloud is not possible this way (the SD card can record at the same time).
- **Sending live** without re-encoding:
  - to [Matchday Control Center](https://github.com/bullemer/matchday-control-center) (broadcast-control) or any MediaMTX over SRT (own
    camera slot), to YouTube, Facebook or Twitch by stream key, or any RTMP/SRT URL
  - resolution and bitrate chosen in the app (1080p 8 Mbit/s down to 360p); the Falcon encodes,
    the phone only forwards, so there is no extra delay or quality loss
  - keeps sending with the screen off
  - the phone can record the same picture to its gallery or to cloud storage
- **SD card tab**: recording controls and the files on the card over Wi-Fi: play, download to
  the phone, delete. **● SD** under the picture starts and stops a card recording from any tab.
- **Pitch**: set the boundary the Falcon tracks in. The Falcon takes three photos; they take the
  place of the preview while you tap the corners and the halfway line, and the app saves them
  as camera angles.
- **Falcon on Wi-Fi**: list of the networks the Falcon sees, password dialog, saved networks
  with "Forget". The Falcon keeps its own hotspot as a fallback.

Not supported: the Falcon's AI boxes. Firmware 6.2.1 sends only video and audio to the phone.

## Install

1. Download `matchday-camera-<version>.apk` from the
   [latest release](https://github.com/bullemer/matchday-camera-android/releases/latest).
2. Open it on the phone and allow installs from that source.
3. Grant camera, microphone, Bluetooth and notification permissions on first start.

Coming from Chamelcon (0.24 or older)? Matchday Camera installs as a separate app with a new
app id (`tv.matchday.camera`). Enter your settings and stream keys again, then uninstall
Chamelcon.

Requires Android 8.0 (API 26) or newer. Tested on a Pixel 8, a Xiaomi 14T and (Falcon) a
Galaxy S25 Ultra with Android 16.

## Quick start

1. **Close the XbotGo app.** The gimbal accepts only one Bluetooth connection.
2. Mount the phone, switch the Chameleon on, open Matchday Camera.
3. Tap **Connect gimbal**. The first time, the app takes the Chameleon it finds; when
   several are in range it shows a list to choose from. Verify its movement, choose the
   sport mode and tap **Start tracking**. Later scans only connect to that saved mount. To change it, release the rig on the
   dashboard, disconnect and hold **Connect gimbal** to forget the saved selection.
   Repeat setup if the Bluetooth address changes.
4. **Live → Send to**: choose where the picture goes:
   - **Matchday Control Center (SRT)**: server address and camera slot (`cam1` to `cam6`), or
     paste a full `srt://…` link
   - **YouTube**, **Facebook** or **Twitch**: paste the stream key into the field below the list
     (**Open YouTube Studio** etc. shows where to find it); ✓ under the field means it is usable
   - **Other**: a full RTMP/SRT URL; **Record only**: nothing goes live
5. Optional: under **Live → Record** tick **Also record to the phone** or **… to the cloud**
   (bucket settings under **Cloud …**).
6. Tap the green **Go live** button at the bottom of the panel.

Keep the phone plugged in for full matches. 1080p streaming plus tracking drains a battery
quickly.

For Control Center, compare the code by **Follow the Control Center** with the phone
code in **Cams**. The mount code is in the title when you hold **Connect gimbal** (and in
the list when several Chameleons are found). Once both match, click
**Bind** on the camera card. A direct Falcon has its own assignment in Control Center.

### Falcon

1. Switch the Falcon on. Close the XbotGo app (the Falcon serves one controller at a time).
2. First time: open Matchday Camera, choose **XbotGo Falcon**, tap **Connect**. If the Falcon is not
   on a network the phone is on, the app offers to join the Falcon's hotspot (`Xbt-F-…`); the
   button is also under **Setup → Falcon hotspot**. On Android 8 or 9 join the hotspot in the
   Wi-Fi settings with the password shown there.
3. Optional, recommended at the pitch: **Setup → Add Wi-Fi network …** puts the Falcon on your
   router or the phone's hotspot. Then connect the phone to the same network and tap **Connect**.
   From then on the phone does not need the Falcon's hotspot: **Connect** finds the Falcon on
   the shared network and recognises it by its id, no Bluetooth needed.
4. **Live**: choose the destination under **Send to** and the quality, then tap the green
   **Go live** button under the picture.

## Remote control

The control server is [Matchday Control Center](https://github.com/bullemer/matchday-control-center), a Linux dashboard for
multi-camera matchday streaming: camera switching, scoreboard, replays, and streaming to
YouTube and others. Matchday Camera is its phone app for XbotGo cameras; it also works without it.

For the scoreboard there is [Score67](https://github.com/bullemer/score67-de)
([score67.de](https://score67.de)): a live scoreboard for football, basketball and tennis,
controlled from a phone. Matchday Control Center can put its overlay on the video, and its
OBS overlay link works in OBS Studio and other mixers too. Matchday Camera itself only sends the camera picture.

The app finds a Matchday Control Center on the same network by itself (Bonjour,
`_matchday._tcp`): an empty address field is filled, a typed address that answers gets a
green tick, and a different one is offered with "tap to use". Typing the address or pasting
the slot's link always works as well.

When sending to the Control Center the app reports to `http://<server>:5000/api/camera-report/<cam>`.
It reports battery, temperature and zoom, and gets back tally, zoom requests, actions (start or
stop the stream, connect the gimbal, start tracking) and stream settings. Turn on
**Follow the Control Center** to let it set mode, resolution, bitrate and latency.
Changes that need a stream restart wait until the camera is no longer on air. The whole
interface is described in the Control Center's
[camera interface](https://github.com/bullemer/matchday-control-center/blob/main/docs/camera-interface.md).

The SRT stream itself is plain MediaMTX style (`streamid=publish:camN`, port 8890), so any SRT
receiver works without the dashboard.

## Build from source

```bash
git clone https://github.com/bullemer/matchday-camera-android.git
cd matchday-camera-android
./gradlew assembleRelease          # JDK 17, Android SDK path in local.properties
adb install -r app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest        # unit tests
```

Useful log tags: `adb logcat -s ChameleonZoom ChameleonCams`.

## Gimbal protocol (short version)

Bluetooth LE service `AE30`. Commands are written to characteristic `AE01` (write without
response), and replies arrive as notifications on `AE02`.

```
AA 55 | len (u16 LE, payload+1) | cmd | payload | CRC-16/XMODEM (LE, over all bytes before)
```

| Cmd | Meaning |
|---|---|
| `p <mode>` | select tracking mode, gimbal replies `F <mode> …` |
| `r …` | capture parameters: turning speed (200 to 1000) and rotation range in degrees (60 to 150) |
| `o 01` / `o 00` | start / stop on-device tracking |
| `A …` | motor speed (manual aim) |
| `q` (rx) | zoom target, int32 LE ÷ 1000 |
| `x` (rx) | debug text (includes current tilt) |

Full details are in [`Protocol.kt`](app/src/main/java/tv/matchday/camera/Protocol.kt) and
[`GimbalBle.kt`](app/src/main/java/tv/matchday/camera/GimbalBle.kt).

## Falcon protocol (short version)

Control runs over the Falcon's own MQTT broker (port 1883, no login). Short topic codes such
as `AZR`→`AZA` (firmware version, serials, hence the id), `BPR`→`BPA` (sport modes), `AVR` (set mode), `ALR` (record),
`ULWSR`/`ULWCR` (scan/join Wi-Fi; the password is sent Base64-encoded), `AYR` (aim: direction
0 up / 1 down / 2 left / 3 right, then 1 start / 2 stop), `APR`→`APA` (highlight mark: result,
u16 count; the marks land in `<day>/.data/<recording>.mark` on the card as JSON with seconds),
`DFR`→`DFA` (pan/tilt in 1/100 degree), `CXR` (switch off), `IBIR` (the Falcon's own RTMP
stream: rtmp(s) address NUL-padded to 512 bytes + resolution 0 = 720p / 1 = 1080p; 4K refused),
`IBKR` (stop), `IBJR`→`IBJA` / `IBLR` (state: 0 live, 1 start failed, 6 idle) and JSON topics for the pitch
boundary (`ElecFence…`) and the scoreboard (`ScoreboardSetReq`, `ScoreboardGetReq`,
`ScoreboardClockCtrlReq` with `START`/`STOP`, `ScoreboardClockTimeSetReq`; style 5 has the clock,
colours are 0xRRGGBB).

Settings and recording, as used since 0.21:

| Topic | What it does |
|---|---|
| `ANR`→`ANA`, `AOR` | read and set the settings of the current sport mode in one binary block: time stamp, resolution of the SD recording, auto zoom, auto tracking, rotation range, anti-flicker. The app sends the Falcon's own block back with only the changed bytes replaced. Refused while recording. |
| `ALR` → `AMR` | record command (start, pause, resume, stop) and its result with an error code. A start that asks for the pitch boundary is refused with 1070 when none is set; 1001 no card, 1002 card must be formatted, 1000 card full, 1010 battery, 1080/1081 heat, 1030 busy. |
| `CGA` | heat warning, one signed byte, retained: -3 chip over 115 °C, -2 battery over 65 °C, -4 battery below 0 °C, 2 battery normal again. No temperature values are sent. |
| `AKR`→`AKA` | record state and seconds recorded (no error code) |
| `CSR`→`CSA` | SD card: usable or not, size and free space in tenths of a GB (little-endian, unlike the rest) |
| `AGR`→`AGA` | format the SD card (exFAT); takes up to a minute and a half |
| `DBR`, `DCR`→`DCA` | zoom by hand (step, or jump to 1x/2x/3x) and the current zoom, 10 to 30 for 1.0x to 3.0x |
| `WBLR`/`GWBLR`, `CMSR`/`CMGR`, `CRR` | white balance lock, format of the SD recording (H.264/H.265) and the anti-flicker choices |

After switching on, the Falcon has no sport mode and reports empty settings until one is set.

The live picture: the phone sends `_connect` and `_startPushStream` (a protobuf with its own
address, an SRT port and a bitrate ladder) under `capture/<falcon-id>/<controller-id>/`. The
Falcon then connects to the phone as an SRT caller and sends one RTP packet per SRT message:
H.264 with a small non-standard prefix, and AAC audio with several frames per packet, each
behind its own small header (length, timestamp). The SD card is served over HTTP (port 80).

Hotspot: every Falcon has its own network name (`Xbt-F-` plus six hex digits derived from the
unit) and a fixed WPA2 password derived from that name (first 11 hex digits of
SHA-256(name + a fixed salt)). The firmware sets it on every start and the official app
computes it the same way, so it cannot be changed.

Discovery: the app searches the local network for the MQTT port (1883) and sends `AZR` to each
host that has it open. A Falcon answers `AZA`: four version bytes (firmware a.b.c, hardware),
then its CPU serial (16 hex characters) and its device serial. Its id is `Xbt-F-` plus the last
six hex digits of SHA-256(CPU serial), the same rule the firmware uses for its hotspot name, so
the answer alone tells which Falcon it is. The Falcon also advertises over Bluetooth LE with its
id as local name and in the manufacturer data; the app uses that only when no Falcon is on any
network the phone is on, to offer joining the Falcon's hotspot.

Details are in the [`falcon`](app/src/main/java/tv/matchday/camera/falcon) package, starting
with [`FalconProtocol.kt`](app/src/main/java/tv/matchday/camera/falcon/FalconProtocol.kt).

## Status

Personal project, used at real matches. Football 11v11 is the only mode tested on a real
Chameleon. Falcon support is new: live preview, sending, sport modes, pitch scan and the Wi-Fi
list are tested on a Falcon with firmware 6.2.1, and so is joining its hotspot from the app
(Galaxy S25 Ultra: the phone leaves its normal Wi-Fi while joined; sending to the internet over
mobile data in that state is not tested). SD-card recording (start, pause, stop) and the
Recordings tab (list, play, download) are tested with a 32 GB card.

New in 0.21: recording to the phone, mute, the choice of microphone, rotation range and
turning speed, picture settings of the phone camera (brightness, locks, frame rate), camera
settings of the Falcon and formatting its SD card. Tested on a Galaxy S25 Ultra with a Falcon
(firmware 6.2.1): every Falcon setting, zoom, formatting, SD recording, recording the Falcon's
picture to the phone with its own sound, muted and with the phone's microphone, and the phone
camera at 60 frames per second with brightness and locks. Not tested: the Chameleon sliders on
a real gimbal, Android versions before 16, phone and cloud recording together.

Fixed in 0.21: recording on the Falcon's SD card did not start unless a pitch boundary was set
(the app always asked for a recording inside the boundary, and the Falcon refuses that without
one), and the reason disappeared from the screen after a few seconds. Confirmed on the Falcon.

New in 0.19: stream keys and cloud recording. Recording and upload are tested with the phone
camera and the Falcon against a self-hosted S3 server; the platform servers are checked for
reachability, but a full broadcast with a real YouTube, Facebook or Twitch key and uploads to
Amazon S3, Google Cloud Storage and Cloudflare R2 still wait for their first real use. Falcon
audio was broken in earlier versions (every frame undecodable) and is fixed in 0.19.

New in 0.20: record only, platform limits, upload speed limit, upload status on the streaming
screens, clean-up of kept copies; all tested with the phone camera and the Falcon.

Reports for other modes, firmware versions, platforms and storage providers are welcome as issues.

## License

[MIT](LICENSE). XbotGo, Chameleon and Falcon are trademarks of their respective owner.
