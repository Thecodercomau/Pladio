# Security

What Pladio does to protect the people who use it, and the rules new code follows. This covers the Windows desktop app in detail; the Android app follows the same rules where they apply.

## Rules

- No automation of user accounts against a platform's terms: no self-bots, no Discord user-token gateway connections, no scraping of private tokens and no reading of browser cookie stores.
- No bundled credentials from other applications. Last.fm and Discord use Pladio's own registered application.
- Network requests go to the services the listener chose. The app does not upload listening history or files without the listener's action.
- Third-party code keeps its license notices. See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

## Secrets on the desktop app

The desktop app seals sign-in secrets (YouTube Music cookies, Subsonic token, Last.fm session, add-on device key) with AES-256-GCM. The key is kept in the Windows Credential Manager through JNA or in `vault.key` encrypted with DPAPI. The test suite keeps a key in memory (`-Dpladio.vault=memory`).

## One instance and links

- A second start talks to the first over the loopback address. The port and a random 256-bit token are in `~/.pladio/instance.json`, created readable by its owner only. A message without the token is dropped, and the token is compared in constant time. At most eight arguments of 512 characters are taken, and each must parse as an `pladio://` link, or it is ignored.
- `pladio://` links open only fixed kinds of page, each id matched against a strict pattern (`DeepLinks.parse`). Nothing in a link is run, fetched as code, or turned into a file path. A song link plays the song, a room link joins the room, and the rest open a page.
- Registering the scheme writes only per-user places: `HKCU\Software\Classes\pladio` on Windows. It is done only when running from an install, so a build run from source changes nothing.

## JavaScript

YouTube's player script is run to work out stream addresses (`desktop/src/shim/java/org/schabi/newpipe/extractor/utils/JavaScript.java`). GraalJS runs it with `allowAllAccess(false)`, so it gets no Java classes, files, threads or network. Rhino runs it with `initSafeStandardObjects()`. No add-on code runs. Add-ons are JSON manifests over HTTPS.

## Releases

Every Windows desktop file attached to a release has a `.sha256` beside it, and the release carries `Pladio-<tag>-desktop-SHA256SUMS.txt` with them all. To check a download:

```powershell
Get-FileHash .\Pladio-v1.2.0-windows-x64-setup.exe -Algorithm SHA256   # compare by eye
```

Signing runs in `.github/workflows/desktop-release.yml` when its repository secrets are set, and is skipped otherwise:

| System | Secrets | What is signed |
|---|---|---|
| Windows | `WINDOWS_CERT_PFX_BASE64`, `WINDOWS_CERT_PASSWORD` | `Pladio.exe` in the portable zip, the MSI and the setup EXE, with signtool, SHA-256 and a DigiCert timestamp. |

The checksums are written after signing, so they match what people download.

## Reporting a problem

Open a private security advisory on the GitHub repository rather than a public issue.
