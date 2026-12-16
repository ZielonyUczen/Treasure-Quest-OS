"""Stable APK publishing policy. No secret is ever printed or included in artifacts."""
import base64
import hashlib
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile


def configuration(key, password, pin):
    if not any((key, password, pin)):
        return False
    if not key or not password or not re.fullmatch(r'[0-9a-fA-F]{64}', pin):
        raise ValueError('Incomplete signing configuration or invalid certificate pin')
    return True


def verify_fingerprint(log, pin):
    digests = re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})\s*$', log, re.M)
    if len(digests) != 1 or digests[0].lower() != pin.lower():
        raise ValueError('APK signer does not match the pinned certificate')
    return digests[0].lower()


def main():
    key = os.environ.get('TQ_ANDROID_KEYSTORE_B64', '')
    password = os.environ.get('TQ_ANDROID_KEYSTORE_PASSWORD', '')
    pin = os.environ.get('TQ_ANDROID_CERT_SHA256', '')
    output = Path(os.environ['GITHUB_OUTPUT'])
    if not configuration(key, password, pin):
        print('::notice::Stable signing not provisioned; tests ran, no installable APK published.')
        with output.open('a') as f: f.write('published=false\n')
        return
    env = os.environ.copy()
    env.pop('TQ_ANDROID_KEYSTORE_B64', None)
    signer = Path(os.environ['ANDROID_HOME']) / 'build-tools/34.0.0/apksigner'
    apk = Path('app/build/outputs/apk/debug/app-debug.apk')
    destination = Path('dist-stable')
    destination.mkdir(exist_ok=False)
    name = 'Treasure-Quest-OS-stable-signed-alpha.apk'
    with tempfile.TemporaryDirectory(dir=os.environ.get('RUNNER_TEMP')) as tmp:
        store = Path(tmp) / 'key.p12'
        store.write_bytes(base64.b64decode(key, validate=True))
        store.chmod(0o600)
        signed = Path(tmp) / name
        subprocess.run([str(signer), 'sign', '--ks', str(store), '--ks-key-alias', 'treasurequest', '--ks-pass', 'env:TQ_ANDROID_KEYSTORE_PASSWORD', '--key-pass', 'env:TQ_ANDROID_KEYSTORE_PASSWORD', '--out', str(signed), str(apk)], env=env, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        result = subprocess.run([str(signer), 'verify', '--verbose', '--print-certs', str(signed)], env=env, check=True, capture_output=True, text=True)
        fingerprint = verify_fingerprint(result.stdout, pin)
        data = signed.read_bytes()
        (destination / name).write_bytes(data)
        (destination / 'SHA256SUMS.txt').write_text(hashlib.sha256(data).hexdigest()+'  '+name+'\n', encoding='ascii')
        (destination / 'SIGNER-SHA256.txt').write_text(fingerprint+'\n', encoding='ascii')
    with output.open('a') as f: f.write('published=true\n')
    print('Verified pinned APK signer: '+fingerprint)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError, KeyError):
        sys.exit('Stable signing failed; no verified APK will be published. Check repository configuration.')
