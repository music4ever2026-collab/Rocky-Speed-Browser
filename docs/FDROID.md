# F-Droid – Aufnahme vorbereiten / Packaging notes

Stand 30.12.2026. **Entwurf für die Aufnahme in den offiziellen F-Droid-Katalog, noch nicht eingereicht oder unabhängig gebaut.** Kein Umzug des GitHub-Projekts, kein Upload eines APK als Ersatz für den Quellcode, keine GitHub-Adminfreigabe. F-Droid baut in seiner eigenen Infrastruktur. Die Uptodown-Einreichung 0.1.26 läuft unverändert.

## 1. Material

- App-ID `de.firetvstick2k2.rockyspeedbrowser`; Android 8 (API 26) bis aktuelle kompatible Versionen, kein maxSdkVersion. targetSdk 35; compileSdk 36.1. Eigener Java/XML-Code, AndroidX WebKit 1.13.0; JUnit 4.13.2 nur Tests. Kein GMS/Firebase/Analytics-/Werbe-SDK direkt deklariert.
- GPL-3.0-only Programmcode; [separate Bildfreigabe](LICENSING.md) für unverändertes Entwicklerporträt; `NonFreeAssets`. Suchanbieter Google (Standard), Bing und DuckDuckGo sind proprietäre Webdienste, optional für Adressleistensuche; direkte Adressen funktionieren unabhängig. Als vorsichtige transparente Kennzeichnung `NonFreeNet` im Entwurf, endgültige Bewertung durch Maintainer. System-WebView/Safe Browsing/Autofill bleiben geräteabhängig; kein eigener Analytics-Dienst. APK-Installation nur vom Nutzer gewünscht, Android-Freigabe und Bestätigung; kein automatisches Nachladen/Installieren ausführbaren Codes.
- Fastlane unter `fastlane/metadata/android/en-US` und `de-DE`: Name, Kurz-/Langbeschreibung, Original-512px-Icon, Änderungsnotizen 28 und 29. Drei echte vom Entwickler am 30.12.2026 zur F-Droid-Vorbereitung bereitgestellte neutrale Screenshots (Startseite, Tab-Übersicht, Hamburger-Menü), ohne persönliche Daten, eingeloggte Konten oder fremde Webseiteninhalte. `images/phoneScreenshots/1.jpg` bis `3.jpg` je Locale, 955 × 2048 px unverändert, ohne EXIF. Keine erfundenen Screenshots. Die UI selbst ist vorwiegend Deutsch; englischer Store-Text ändert nicht die App-Sprache.
- [Entwurfsantrag in Englisch](fdroid/REQUEST.md) und [fdroiddata-YAML-Entwurf](fdroid/metadata/de.firetvstick2k2.rockyspeedbrowser.yml). YML ist nicht im F-Droid-Repository veröffentlicht. Vor einer Einreichung aktuellen Kandidaten und endgültige Anti-Features kontrollieren.

## 2. Gepinnter geprüfter GitHub-Referenz-Build

- Quellcommit `f3b574ddc6c33167f9f4757ac7a62640c2ff05b4`, Tag `rocky-speed-browser-build-28-1`, Version **0.1.28**, versionCode **28**. GitHub-Run [#28](https://github.com/music4ever2026-collab/Rocky-Speed-Browser/actions/runs/52842570436) checks und signed-preview erfolgreich, Zertifikatskontinuität und echtes APK bestätigt. APK 1.207.757 Byte, SHA-256 `887f8b4f46cd676f92d1206e0b85639efaa200476f484b08d4f23549d57c00e3`. Öffentlicher SHA-256-Fingerabdruck des APK-Signierzertifikats: `c60dfdc891073bc345a1f71a7e7132b14e85d8073a276b97d25eb2f6f473a74a` (nicht Dateihash von SIGNER-SHA256.txt).
- Werkzeugchain des tatsächlich geprüften Upstream-Runs: JDK 17, Gradle 9.6.0, Android Gradle Plugin 9.5.0, Android SDK Platform 36.1 und Build Tools 36.1.0. Der F-Droid-Builder muss diese tatsächlich unterstützen; keine bestätigte F-Droid-Buildbarkeit und kein unabhängiger Rebuild. Im gepinnten #28-Quellstand fehlte eine Gradle-Wrapper-Konfiguration; F-Droids öffentliches [gradlew-fdroid-Skript](https://gitlab.com/fdroid/gradlew-fdroid/-/raw/main/gradlew.py) erkennt die Version aus `gradle/wrapper/gradle-wrapper.properties` (AGP-9.5-Automapping in der eingesehenen Fassung noch nicht vorhanden). Deshalb wird für den nächsten Dev-Stand ausschließlich die textbasierte Versionsdatei für Gradle 9.6.0 mit [offiziellem Distribution-SHA256](https://services.gradle.org/distributions/gradle-9.6.0-bin.zip.sha256) hinzugefügt; kein fremdes Wrapper-JAR, keine Änderung der bisherigen CI. Für den endgültigen Kandidaten den nächsten bestätigten Tag mit Fastlane/Gradle-Pin verwenden und das YAML aktualisieren. Falls die Werkzeugchain beim Builder nicht unterstützt wird, erst kompatible, erneut überprüfte Versionen vereinbaren, nicht blind downgraden.

## 3. Unsigned-Rebuild (für Maintainer, nicht ausgeführt)

Nur in sauberem, getrenntem Checkout des obigen Commits, ohne Keystore, ohne `ANDROID_KEYSTORE_*` Umgebungsvariablen oder Zugangsdaten. SDK/Gradle ausschließlich offizielle, geprüfte Distributionen. Aus der Projektwurzel unter JDK 17 mit bereits installierter passender Toolchain:

```sh
# Checkout des exakt geprüften Commits; nicht development HEAD.
git clone https://github.com/music4ever2026-collab/Rocky-Speed-Browser.git Rocky-Speed-Browser
cd Rocky-Speed-Browser
git checkout --detach f3b574ddc6c33167f9f4757ac7a62640c2ff05b4
# SDK-Platform android-36.1, Build-Tools 36.1.0, Gradle 9.6.0 bereitstellen.
gradle --no-daemon --no-configuration-cache :app:assembleRelease -ProckyBuildCode=28
```

Erwartetes Ergebnis: unsigned APK unter `app/build/outputs/apk/release/`. Mit `aapt dump badging` App-ID, versionCode 28, versionName 0.1.28, minSdk 26 und keine Debuggable-Markierung überprüfen. F-Droid hält den Versionscheck aktiv (kein novcheck). Anschließend unabhängige Reproduktion gegen das öffentliche Referenz-APK prüfen, z. B. via F-Droid-Verifikationspipeline/Signaturkopie; kein privater Schlüssel erforderlich. Ein erfolgreich gebauter GitHub-Build ist **kein Beweis** für eine bytegenau reproduzierbare APK.

## 4. Signatur und Updates – wichtig

Bevorzugt Upstream-Signatur nach erfolgreicher Reproduktion (Binaries und AllowedAPKSigningKeys im Rezept). So können Uptodown-/GitHub-/F-Droid-Nutzer bei gleicher App-ID und höherem versionCode ohne Neuinstallation aktualisieren. Bei abweichendem F-Droid-Schlüssel ist das nicht möglich; dann vor Veröffentlichung bewusst entscheiden. Keine Signaturschlüssel übermitteln und keine App-ID ändern.

Der Upstream-Build nimmt `rockyBuildCode` aus GitHubs Run-Nummer. Ohne Property entsteht Version 0.1.1 – für F-Droid falsch. Der Entwurf setzt deshalb 28 ausdrücklich und verwendet **zunächst keine automatische Versionsprüfung**. Die Build-ID und das Referenz-APK müssen stets zusammenpassen. `rocky-speed-browser-build-%c-1` gilt bei Release-Run-Attempt 1; bei einem Wiederholungsversuch die echte Referenz-URL prüfen. Künftige automatische Updates: feste, maschinenlesbare Versionen im getaggten Source-Stand, stabile Release-Tags statt aller Dev-Prereleases; CI- und Metadatenregeln gemeinsam prüfen, monotone Versionscodes und Signaturkontinuität bewahren. Keine Aktivierung von AutoUpdateMode vor dieser Anpassung und Freigabe. **#29 ist zusätzlich grün**, Commit `d2bb3c8db12c1684e07849834924b2ef2573038b`, Tag `rocky-speed-browser-build-29-1`, APK SHA-256 `6ae290bd63e070376014a51d0a8d9f2fd1ea257a2cfccc9bbb84fa5aef33b202`, Signer-Dateidigest unverändert. #29 enthält bereits Texte/Gradle-Pin, aber noch nicht die Screenshots. F-Droid übernimmt Fastlane-Dateien aus dem veröffentlichten Kandidaten-Tag; für die endgültige Einreichung daher den nächsten tatsächlich verifizierten Release-Tag **mit allen drei Screenshots** als Kandidaten wählen; dabei vollständigen Commit-Hash, versionName/versionCode, gradleprops, Referenz-URL/Digests gemeinsam aktualisieren.

## 5. Nächste Schritte

- [x] GNU GPL-3.0-only, Portraitweitergaberecht und Datenschutzerklärung dokumentiert.
- [x] DE/EN Fastlane-Texte, Original-Icon, Änderungsnotizen und Rezeptentwurf vorbereitet; #28 als GitHub-Referenz belegt.
- [x] [Statische Maven-POM-Vorprüfung](fdroid/DEPENDENCIES.md): 16 deklarierte Laufzeit-/Compile-Artefakte, alle Apache-2.0; Gradle-Version 9.6.0 samt offizieller SHA-256 textbasiert festgelegt.
- [x] Drei neutrale echte Screenshots in den Upstream-Fastlane-Verzeichnissen bereitgestellt.
- [ ] Vollständige Gradle-Auflösung aller transitiven Laufzeitabhängigkeiten und deren Lizenzen prüfen, F-Droid-Scanner ohne Ausnahmen bestehen. Kein manuell gestarteter Build durch Assistent.
- [ ] Unabhängigen F-Droid-Rebuild/Verifikation und Signaturstrategie bestätigen; Kandidatenstand inkl. Fastlane endgültig wählen. Versionsautomatik gesondert absichern.
- [ ] Entwickler kann über GitLab [Request for Packaging](https://gitlab.com/fdroid/rfp/-/issues/new) einen Antrag stellen, oder nach erfolgreichem F-Droid-Test die Metadaten als Merge Request in [fdroiddata](https://gitlab.com/fdroid/fdroiddata) einreichen. RFP allein ist keine Aufnahmezusage. Login/Einreichung/öffentliche Kommunikation nur durch Nutzer bzw. mit gesonderter Freigabe. Keine Main-Änderung.

Offizielle Quellen: [Quick Start](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/), [Build Metadata](https://f-droid.org/docs/Build_Metadata_Reference/), [Inclusion](https://f-droid.org/docs/Inclusion_Policy/), [Anti-Features](https://f-droid.org/docs/Anti-Features/), [reproduzierbare Builds](https://f-droid.org/docs/Reproducible_Builds/), [Entwickler-FAQ](https://f-droid.org/docs/FAQ_-_App_Developers/).
