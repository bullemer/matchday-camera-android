# Matchday Camera – Privacy policy

*Last updated: 14 December 2026*

Matchday Camera is an Android app that streams and records sports video from the phone's camera, an
XbotGo Chameleon gimbal or an XbotGo Falcon camera. It is published by

Navisense GmbH, Dorothea-Bernstein-Weg 28, 22081 Hamburg, Germany
E-mail: contact@navisense.de

## Short version

**Matchday Camera does not collect any personal data. Nothing you do in the app is sent to us.** The
app has no account, no analytics, no advertising and no crash service. Video only goes where
you send it. When linked to your Control Center, the app also sends camera status and device
identifiers to that destination.

## What the app uses and why

| Permission | Used for | Leaves the phone? |
|---|---|---|
| Camera | Filming with the phone camera (Chameleon and phone camera screens) | Only as the stream or recording you start, to the destination you choose |
| Microphone | Sound for the stream or recording, if you choose the phone's microphone | Same as above |
| Bluetooth | Controlling the XbotGo Chameleon gimbal; finding a Falcon nearby when it is not on your network | The linked Control Center receives a derived ID for the selected Chameleon. The raw Bluetooth address stays local |
| Location (approximate and precise) | Android only shows an app the name of the Wi-Fi network (SSID) when it has location access. Matchday Camera reads the network name to recognise the Falcon's own hotspot. On Android 8–11 Bluetooth scanning also needs it | **No.** The app never reads or stores your location |
| Wi-Fi and network state, change Wi-Fi | Finding the Falcon on your network and joining its hotspot | Only to the Falcon on your local network |
| Notifications | Showing that a stream is running and warnings such as an overheating Falcon | No |
| Run in the background (foreground service) | Keeping a stream, recording or upload running while the screen is off | No |

## Where your video goes

Only to the destinations you set up yourself:

- a live platform you choose (YouTube, Facebook, Twitch) with your own stream key,
- your own Matchday Control Center / broadcast-control laptop or another address you enter,
- your phone's gallery (album "Matchday"),
- a cloud storage bucket you own (S3-compatible: AWS, Cloudflare R2, Google Cloud Storage, MinIO
  or similar), using access keys you enter,
- the SD card in your Falcon.

The data you send there is governed by the privacy terms of that service, not by Navisense.
Navisense never receives your video.

## Recognising cameras

The app stores a random installation ID and remembers your chosen Chameleon using a code
derived from its Bluetooth address. The same mount can be recognised across phones while
that address remains stable. When the dashboard link is active, your Control Center receives
the installation ID and, in Chameleon mode, the saved mount ID. It can save the binding and
include derived aliases in recording metadata. Release the binding on the dashboard before
switching devices. Holding **Connect gimbal** while disconnected lets you forget the mount.

## What the app stores on the phone

Settings, stream keys and cloud access keys. Keys are encrypted with the Android Keystore of
your phone. Recordings are stored where you choose (gallery or the app's folder). The app is
excluded from Android backups so keys never leave the phone. Uninstalling the app deletes all of
it except recordings you saved to the gallery.

## Crash reports

If the app closes unexpectedly, it keeps a short technical report (app and Android version,
phone model, error message) on the phone. The start screen then offers to report it: "Report"
opens a prefilled issue on GitHub (github.com/bullemer/matchday-camera-android) in your browser, where you can
read and change the text before you decide to send it. Nothing is sent without that step.
Sending an issue is subject to GitHub's privacy statement.

## Children

The app is not directed at children.

## Your rights

Since Navisense does not receive personal data from the app, there is no data held by us to
access, correct or delete. For questions, write to contact@navisense.de. You can also complain
to a data protection supervisory authority, for example the Hamburg Commissioner for Data
Protection and Freedom of Information.

## Changes

If the app's handling of data changes, this page is updated before the new version is released.

*Matchday Camera works with XbotGo Chameleon and XbotGo Falcon. It is not affiliated with, endorsed by
or sponsored by XbotGo. XbotGo, Chameleon and Falcon are trademarks of their respective owners.*
