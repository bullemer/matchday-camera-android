#!/usr/bin/env python3
"""Fill the Google Play listing of Matchday Camera and upload a bundle (Android Publisher API v3).

The Play app must exist first: create it in the Play Console and upload the first bundle there by
hand (Play only learns the package name tv.matchday.camera from that first upload). The service
account needs access to the app (Play Console → Users and permissions).

  tool/play_publish.py check                      # access + current tracks; changes nothing
  tool/play_publish.py listing                    # texts (en-US, de-DE), icon, feature graphic, screenshots
  tool/play_publish.py upload app.aab --track internal [--status completed] [--notes "What's new: …"]

Texts come from docs/play/store-listing.md, pictures from docs/icon.png, docs/play/feature-graphic.png
and docs/play/screenshots/*.png. Key file: $PLAY_KEY_FILE or
~/.config/heizungstrainer/play-service-account.json (the Navisense publisher account; never in the repo).
Needs `requests` and `cryptography`.
"""
import argparse
import base64
import json
import os
import re
import sys
import time
from pathlib import Path

import requests
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding

PACKAGE = 'tv.matchday.camera'
ROOT = Path(__file__).resolve().parent.parent
KEY_FILE = os.environ.get('PLAY_KEY_FILE') or os.path.expanduser('~/.config/heizungstrainer/play-service-account.json')
API = f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}'
UPLOAD_API = f'https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE}'
CONTACT_EMAIL = 'contact@navisense.de'
WEBSITE = 'https://github.com/bullemer/matchday-camera-android'
LIMITS = {'title': 30, 'shortDescription': 80, 'fullDescription': 4000}


def _b64(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b'=').decode()


def access_token() -> str:
    key = json.loads(Path(KEY_FILE).read_text())
    now = int(time.time())
    head = _b64(json.dumps({'alg': 'RS256', 'typ': 'JWT'}).encode())
    claims = _b64(json.dumps({
        'iss': key['client_email'], 'scope': 'https://www.googleapis.com/auth/androidpublisher',
        'aud': key['token_uri'], 'iat': now, 'exp': now + 3600,
    }).encode())
    signer = serialization.load_pem_private_key(key['private_key'].encode(), password=None)
    signature = signer.sign(f'{head}.{claims}'.encode(), padding.PKCS1v15(), hashes.SHA256())
    response = requests.post(key['token_uri'], data={
        'grant_type': 'urn:ietf:params:oauth:grant-type:jwt-bearer',
        'assertion': f'{head}.{claims}.{_b64(signature)}',
    }, timeout=30)
    response.raise_for_status()
    return response.json()['access_token']


def ok(response: requests.Response) -> dict:
    if not response.ok:
        sys.exit(f'Play API {response.status_code} on {response.request.method} {response.url}:\n{response.text}')
    return response.json() if response.content else {}


def listings() -> dict:
    """{'en-US': {title, shortDescription, fullDescription}, 'de-DE': {...}} from store-listing.md."""
    text = (ROOT / 'docs/play/store-listing.md').read_text()
    result = {}
    for language, section in re.findall(r'^## .*?\((en-US|de-DE)[^)]*\)\n(.*?)(?=^## |\Z)', text, re.S | re.M):
        inline = re.findall(r'`([^`\n]+)`', section.split('```')[0])
        entry = {
            'title': inline[0],
            'shortDescription': inline[1],
            'fullDescription': section.split('```')[1].strip(),
        }
        for field, limit in LIMITS.items():
            if len(entry[field]) > limit:
                sys.exit(f'{language} {field}: {len(entry[field])} characters, limit {limit}')
        result[language] = entry
    if set(result) != {'en-US', 'de-DE'}:
        sys.exit(f'store-listing.md: expected en-US and de-DE, found {sorted(result)}')
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest='command', required=True)
    sub.add_parser('check')
    sub.add_parser('listing')
    up = sub.add_parser('upload')
    up.add_argument('aab')
    up.add_argument('--track', default='internal', choices=['internal', 'alpha', 'beta', 'production'])
    up.add_argument('--status', default='draft', choices=['draft', 'completed'],
                    help='draft: finish in the Play Console (default); completed: roll out / send to review')
    up.add_argument('--notes', help='release notes, en-US, max. 500 characters')
    args = parser.parse_args()
    if args.command == 'upload' and args.notes and len(args.notes) > 500:
        sys.exit(f'release notes: {len(args.notes)} characters, limit 500')
    texts = listings() if args.command == 'listing' else None

    session = requests.Session()
    session.headers['Authorization'] = f'Bearer {access_token()}'
    edit = ok(session.post(f'{API}/edits', timeout=60))['id']
    base = f'{API}/edits/{edit}'

    if args.command == 'check':
        for track in ok(session.get(f'{base}/tracks', timeout=60)).get('tracks', []):
            releases = [(r.get('name'), r.get('status'), r.get('versionCodes')) for r in track.get('releases', [])]
            print(f"{track['track']}: {releases}")
        for item in ok(session.get(f'{base}/listings', timeout=60)).get('listings', []):
            print(f"listing {item['language']}: {item.get('title')!r}")
        session.delete(base, timeout=60)
        return

    if args.command == 'listing':
        ok(session.patch(f'{base}/details', json={
            'defaultLanguage': 'en-US', 'contactEmail': CONTACT_EMAIL, 'contactWebsite': WEBSITE,
        }, timeout=60))
        pictures = {
            'icon': [ROOT / 'docs/icon.png'],
            'featureGraphic': [ROOT / 'docs/play/feature-graphic.png'],
            'phoneScreenshots': sorted((ROOT / 'docs/play/screenshots').glob('*.png')),
        }
        for language, entry in texts.items():
            ok(session.put(f'{base}/listings/{language}', json={'language': language, **entry}, timeout=60))
            for kind, files in pictures.items():
                ok(session.delete(f'{base}/listings/{language}/{kind}', timeout=60))
                for file in files:
                    ok(session.post(f'{UPLOAD_API}/edits/{edit}/listings/{language}/{kind}',
                                    params={'uploadType': 'media'}, data=file.read_bytes(),
                                    headers={'Content-Type': 'image/png'}, timeout=300))
            print(f'{language}: texts, icon, feature graphic, {len(pictures["phoneScreenshots"])} screenshots')
    else:
        bundle = ok(session.post(f'{UPLOAD_API}/edits/{edit}/bundles', params={'uploadType': 'media'},
                                 data=Path(args.aab).read_bytes(),
                                 headers={'Content-Type': 'application/octet-stream'}, timeout=900))
        release = {'versionCodes': [str(bundle['versionCode'])], 'status': args.status}
        if args.notes:
            release['releaseNotes'] = [{'language': 'en-US', 'text': args.notes}]
        ok(session.put(f'{base}/tracks/{args.track}', json={'track': args.track, 'releases': [release]}, timeout=60))
        print(f"versionCode {bundle['versionCode']} → {args.track} ({args.status})")

    ok(session.post(f'{base}:commit', timeout=120))
    print('committed')


if __name__ == '__main__':
    main()
