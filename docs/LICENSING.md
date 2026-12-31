# Lizenz und Rechte / License and notices

Rocky Speed Browser: Copyright © 2026 Andre (music4ever2026-collab) and respective contributors.

Der eigene Programmquellcode dieses Projekts wird ab dem Lizenz-Commit unter der GNU General Public License, Version 3 (SPDX: GPL-3.0-only), veröffentlicht. Der vollständige unveränderte Lizenztext steht in LICENSE und wird in der APK als assets/LICENSE.txt mitgeliefert. Weiterverbreitung und Änderungen sind nach den Bedingungen der GPL erlaubt; bei Weitergabe einer geänderten Version gelten insbesondere die Pflichten zur Bereitstellung des zugehörigen Quellcodes und zum Erhalt der Lizenzhinweise. Keine Gewährleistung im Umfang der Lizenz.

The project's original program source code is licensed under GNU GPL version 3 only. See LICENSE. Corresponding source for each signed GitHub release is available at its exact release tag, including build scripts. Preserve notices when redistributing. No private signing keys are included or required to build your own version.

## Separat lizenzierte Bestandteile / Separately licensed components

- AndroidX WebKit 1.13.0 (Android Open Source Project / AndroidX contributors), Apache License 2.0; https://developer.android.com/jetpack/androidx/releases/webkit and https://www.apache.org/licenses/LICENSE-2.0 . Der vollständige Apache-2.0-Lizenztext liegt in docs/LICENSE-APACHE-2.0.txt und assets/APACHE-2.0.txt; Originalhinweise der Bibliotheken bleiben erhalten. Android System WebView ist die externe, auf dem Gerät installierte Engine, nicht Bestandteil des Rocky-Quellcodes oder der Rocky-APK.
- JUnit 4.13.2, Eclipse Public License 1.0, ausschließlich Testabhängigkeit; https://github.com/junit-team/junit4/blob/r4.13.2/LICENSE-junit.txt . Keine JUnit-Bibliothek in der Produktiv-APK.
- Das eigene programmatisch erstellte Vektor-Appsymbol ist Teil des GPL-lizenzierten Projekts. Für das separat eingebettete gemeinsame Entwicklerporträt gilt ausschließlich die nachstehende Bildfreigabe.
- Namen und Marken Dritter, Inhalte besuchter Webseiten und extern bereitgestellte Schriftarten/Medien werden nicht durch die Rocky-Lizenz freigegeben.

## Entwicklerporträt / Developer portrait – separate redistribution permission

Betroffen ist ausschließlich `app/src/main/assets/developer-team.webp` (Git-Blob `a81f912da533de0f86d7aafbbf9b4b7724134437`, SHA-256 `1755ed5629d7d3e2674e9fd2981ee849316fca91b500a69a4760b0367ff825c8`). Der Projektinhaber hat am 30.12.2026 die unveränderte Weiterverbreitung dieses Porträts als Bestandteil von Rocky Speed Browser ausdrücklich erlaubt, auch über F-Droid, andere App-Stores und Mirrors sowie in den zugehörigen Quellcodepaketen. Diese Erlaubnis gilt im Umfang seiner Rechte am Bild und seiner Einwilligung in die Weitergabe seines Bildnisses. Die Rechtehinweise sind beizubehalten. Keine allgemeine Freigabe zur separaten Nutzung, Veränderung oder Verwendung außerhalb der App und ihres zugehörigen Quellcodes; alle weiteren Rechte bleiben vorbehalten. Die GPL-3.0-only-Rechte am Programmcode werden dadurch nicht eingeschränkt. Das Porträt darf durch ein anderes Motiv ersetzt oder weggelassen werden.

This permission applies only to the exact developer portrait identified above. On 2026-12-30 the project owner expressly permitted redistribution of the unmodified portrait as part of Rocky Speed Browser, including through F-Droid, other app stores and mirrors and in corresponding source packages, to the extent of the rights held by the project owner and the consent to distribution of his likeness. Preserve the notices. No general permission for standalone use, alteration or reuse outside the app and its corresponding source; all other rights reserved. This does not restrict GPL-3.0-only rights in the program code. The portrait may be omitted or replaced.

Für F-Droid ist daher `NonFreeAssets` (Non-Free Assets) als Anti-Feature vorzusehen und transparent zu begründen. Dies ist eine beabsichtigte Kennzeichnung, keine bereits erfolgte F-Droid-Freigabe. Siehe https://f-droid.org/docs/Inclusion_Policy/ und https://f-droid.org/docs/Anti-Features/ .

## Vorbereitung weiterer Vertriebskanäle (offen)

- Uptodown: 0.1.26 am 31.12.2026 veröffentlicht. Signierte 0.1.37 als Update-Kandidat mit entsprechender Quelle unter `rocky-speed-browser-build-37-1`; Einreichung vom Entwickler am 31.12.2026 um 22:27 MEZ bestätigt; Freigabe offen.
- F-Droid: vollständige Abhängigkeits-/Lizenz- und Buildprüfung (inklusive transitiver AndroidX-Artefakte, SDK/AGP-Verfügbarkeit und reproduzierbarer Versionierung), separate Bildfreigabe dokumentiert; NonFreeAssets-Kennzeichnung, Metadaten, kompatibler signatur-/update-sicherer Vertriebsweg. Die GPL allein garantiert keine Aufnahme.
- Für jedes künftig veröffentlichte Binärpaket müssen vollständiger entsprechender Quellcode, Lizenztext und Drittanbieterhinweise verfügbar bleiben. Kein Zugriff auf private Signierschlüssel, keine Änderung der App-ID oder Signatur.

Stand: 30.12.2026. Nur Rocky Speed Browser; keine Lizenzänderung für Rocky Media Center, Rocky Browser TV oder andere Projekte.
