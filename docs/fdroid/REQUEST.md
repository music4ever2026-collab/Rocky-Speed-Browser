# F-Droid – draft request for packaging (not submitted)

**Title:** Rocky Speed Browser

**Application ID:** `de.firetvstick2k2.rockyspeedbrowser`

I am the upstream developer and would like Rocky Speed Browser to be considered for inclusion in the official F-Droid repository. It is a lightweight WebView-based browser with local tabs, bookmarks/history, desktop presentation and developer tools. The app does not require an account or include advertising/analytics SDKs.

- Source repository: https://github.com/music4ever2026-collab/Rocky-Speed-Browser
- GPL-3.0-only license: https://github.com/music4ever2026-collab/Rocky-Speed-Browser/blob/f3b574ddc6c33167f9f4757ac7a62640c2ff05b4/LICENSE
- Separate portrait permission (NonFreeAssets): https://github.com/music4ever2026-collab/Rocky-Speed-Browser/blob/f3b574ddc6c33167f9f4757ac7a62640c2ff05b4/docs/LICENSING.md
- Privacy information: https://github.com/music4ever2026-collab/Rocky-Speed-Browser/blob/development/PRIVACY.md
- Build recipe draft and instructions: https://github.com/music4ever2026-collab/Rocky-Speed-Browser/blob/development/docs/FDROID.md
- Fastlane listing assets: https://github.com/music4ever2026-collab/Rocky-Speed-Browser/tree/development/fastlane/metadata/android
- Reference upstream preview: https://github.com/music4ever2026-collab/Rocky-Speed-Browser/releases/tag/rocky-speed-browser-build-28-1 (0.1.28, versionCode 28)

Please consider the upstream-signed reproducible-build route, to avoid incompatible updates between GitHub, Uptodown and F-Droid. We can supply the public signed reference APK and certificate fingerprint, not the private signing key. Independent F-Droid build and reproducibility have not yet been verified. See build instructions and the draft metadata file. The proposed NonFreeNet label reflects the optional proprietary search providers; direct URL navigation does not depend on them. Three real neutral screenshots have been added to the upstream Fastlane metadata; please use the verified release containing those assets.

---

**Before submitting:** confirm the current verified reference release and metadata at the exact intended commit, confirm all three screenshots are in the selected tag, check the submission form's current checklist, and leave independent F-Droid build/reproducibility checks honestly unchecked if incomplete. No GitHub administrator access, token or private signing material is needed. The draft must be submitted by the developer or with separate authorization.
