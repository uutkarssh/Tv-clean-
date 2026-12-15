#!/usr/bin/env python3
"""Regenerate PinnedLauncher in core/trust/Pins.kt from the freshly built launcher asset.

Reads the APK's own version and its signing certificate, so the pin is what was really built:
the verifyLauncherPin task and the runtime BundledLauncherPin check then guard the asset.
"""
import glob
import hashlib
import os
import re
import shutil
import subprocess
import sys

APK = 'android/platform/src/main/assets/bundled/cleanyourtv-launcher.apk'
CURTAIN_MARKER = 'object PinnedCurtain'


def find_tool(name):
    """apksigner/aapt from $ANDROID_HOME/build-tools/*/ (newest first), else from PATH."""
    home = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    if home:
        for d in sorted(glob.glob(os.path.join(home, 'build-tools', '*')), reverse=True):
            p = os.path.join(d, name)
            if os.path.exists(p):
                return p
    return shutil.which(name)


data = open(APK, 'rb').read()
sha = hashlib.sha256(data).hexdigest()
size = len(data)

vc, vn = None, None
aapt = find_tool('aapt')
if aapt:
    out = subprocess.run([aapt, 'dump', 'badging', APK], capture_output=True, text=True).stdout
    m = re.search(r"package: name='([^']+)'.*?versionCode='(\d+)' versionName='([^']+)'", out)
    if m:
        vc, vn = int(m.group(2)), m.group(3)
else:
    print('aapt not found; the version stays as written in Pins.kt', file=sys.stderr)

cert = None
apksigner = find_tool('apksigner')
if apksigner:
    out = subprocess.run([apksigner, 'verify', '--print-certs', APK], capture_output=True, text=True)
    m = re.search(r'certificate SHA-256 digest:\s*([0-9a-f]{64})', out.stdout + out.stderr)
    if m:
        cert = m.group(1)
if cert is None:
    sys.exit('apksigner could not read the signing certificate; refusing to guess the pin')

p = 'core/trust/src/main/kotlin/tv/cleanyour/core/trust/Pins.kt'
t = open(p, encoding='utf-8').read()

# Patch ONLY PinnedLauncher: PinnedCurtain (later in the same file) pins upstream's own
# curtain APK and must never be touched here. Its constants would otherwise match too.
i = t.index(CURTAIN_MARKER)
head, tail = t[:i], t[i:]


def repl(t, pat, new):
    t2, k = re.subn(pat, new, t)
    assert k == 1, f'pattern not found (or found {k}x): {pat}'
    return t2


if vc is not None:
    head = repl(head, r'const val VERSION_CODE = \d+L', 'const val VERSION_CODE = %dL' % vc)
    head = repl(head, r'const val VERSION_NAME = "[^"]*"', 'const val VERSION_NAME = "%s"' % vn)
head = repl(head, r'const val SIZE = [\d_]+L', 'const val SIZE = %dL' % size)
head = repl(head, r'const val SHA256 = "[0-9a-f]{64}"', 'const val SHA256 = "%s"' % sha)
head = repl(head, r'const val SIGNER_SHA256 = "[0-9a-f]{64}"', 'const val SIGNER_SHA256 = "%s"' % cert)

# PinnedCurtain (in `tail`): same one key as the launcher (RFC-CURTAIN-1: both TV apps are
# signed with it), size and sha256 from the freshly built curtain asset.
CURTAIN_APK = 'android/platform/src/main/assets/bundled/cleanyourtv-curtain.apk'
cdata = open(CURTAIN_APK, 'rb').read()
csha = hashlib.sha256(cdata).hexdigest()
tail = repl(tail, r'const val SIZE = [\d_]+L', 'const val SIZE = %dL' % len(cdata))
tail = repl(tail, r'const val SHA256 = "[0-9a-f]{64}"', 'const val SHA256 = "%s"' % csha)
tail = repl(tail, r'const val SIGNER_SHA256 = "[0-9a-f]{64}"', 'const val SIGNER_SHA256 = "%s"' % cert)
open(p, 'w', encoding='utf-8').write(head + tail)
print('PinnedCurtain: size=%d sha256=%s (signer: the launcher key, one signer for both TV apps)' % (len(cdata), csha))
print('Pins.kt: versionCode=%s versionName=%s size=%d' % (vc, vn, size))
print('        sha256=%s' % sha)
print('        signer=%s' % cert)
