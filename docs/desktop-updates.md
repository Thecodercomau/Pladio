# Desktop updates

The Pladio Windows desktop app (the Kotlin app in `desktop/`) looks for a newer GitHub release and can download and start its installer from inside the app. Nothing downloaded runs unless it passes two checks.

## How an update is checked

1. The app reads the newest release from the GitHub API and compares its tag (`v1.2.0`) with its own version.
2. It downloads the release's checksum list and the list's signature: `Pladio-<tag>-desktop-SHA256SUMS.txt` and `…-desktop-SHA256SUMS.txt.sig`.
3. The signature is an Ed25519 signature over the list's exact bytes, base64 on one line. The app checks it with the public key built into it, `keys/desktop-update-ed25519.pem`.
4. It downloads the Windows installer and checks its SHA-256 against the signed list.

If the key isn't built in, the list has no signature, the signature is wrong, or the file's SHA-256 doesn't match, the app doesn't run anything. It offers the release page instead.

## The signing key

The release workflows sign the checksum lists with the private key in the repository secret `DESKTOP_UPDATE_SIGNING_KEY` (PEM). Without that secret the lists go up unsigned, and the app only points to the release page.

To make the key, on your own computer:

    scripts/release/new-desktop-update-key.sh

It writes `keys/desktop-update-ed25519.pem` (the public key, to commit) and prints the private key once, to paste into the secret. Keep no other copy of the private key in the repository.

To change the key, run the script again, commit the new public key and replace the secret. Apps built with the old key then stop installing updates and point to the release page.

## What "install" does on Windows

The app runs `Pladio-<tag>-windows-x64-setup.exe`, then quits. A copy that wasn't installed from a release (run from the source or an unpacked folder) only offers the release page.

## When it looks

Pladio looks when it starts, at most every six hours, and from Settings → About. If GitHub's API refuses (it allows 60 requests an hour from one address), it reads the version from the release page's redirect and builds the file address from the name every release uses. Each look is one request to the GitHub API for the newest release. The checksum list and its signature are fetched only when that release is newer.
