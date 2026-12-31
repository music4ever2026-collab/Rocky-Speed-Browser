# Rocky Speed Browser – Funktionsfahrplan

Ziel: eigenständiger, schneller und schlanker mobiler Browser, besonders für Streaming und Web-Entwicklung. Native Bedienoberfläche (Dark Navy / Neonblau, auch auf kleinen Tablets), Chromium-WebView für vorhandene moderne Webstandards. Chrome ist die Bedienungsreferenz, **keine zugesicherte Funktionsparität oder Geschwindigkeitsmessung**. Funktionen werden in Etappen umgesetzt und auf echten Geräten geprüft.

## 1. Browser-Fundament · Dezember 2026
- [x] Eigenes Repository, eigener Entwicklungsbranch und eigene Android-Paket-ID. RMC und Rocky Browser TV unverändert.
- [x] Native Hauptansicht, HTTPS-first Adresse/Suche, HTTP sichtbar unverschlüsselt, Navigation, Neu laden/Stopp.
- [x] Bis zu 100 Tabs, maximal zwölf gleichzeitig geladene WebViews (leere Tabs erst bei Navigation; älteste inaktive Renderer bei Bedarf freigeben), kein Hintergrund-Prefetch; Tabwechsel, Tab schließen, expliziter langer Linkdruck: neuer Tab/Kopieren, Renderer-Ausfall auffangen ohne automatisches Reload.
- [x] Lokale Lesezeichen (128), Verlauf (200), Verlauf löschen separat von Cookies; einfache Seitensuche mit Trefferzahl und vor/zurück, Teilen via Android-Chooser. Desktopmodus pro Tab. Keine Suchanfragen bei bloßem Tippen; keine Cloud-Synchronisierung.
- [x] HTML5-Video-Vollbild, keine erzwungene Orientierung, Rückweg, Display bleibt im Vollbild aktiv. Datei-Auswahl über Android-Chooser nur auf ausdrückliche Auswahl; explizite Downloadbestätigung (normale HTTP(S)-URLs, keine kopierten WebView-Anmeldedaten; keine Blob-Downloads in diesem Paket).
- [x] Dev-Menü ohne zusätzliche Android-Entwickleroptionen: momentanes DOM, separater GET-Quelltext, Tab-Konsole, Seiteninfo. Paginierter Text, Suche, Kopieren; keine JavaScript-Bridge zu fremden Seiten, kein Remote-Debugging.
- [x] Sichere Grundregeln: Zertifikate nicht umgehen, kein globaler Mixed-Content-Modus, explizite HTTP-URLs markiert, keine Auto-Weitergabe von WebView-Cookies für Raw Source/Downloads, Kamera/Mikrofon/Standort und weitere WebView-Berechtigungen nicht automatisch erteilen, keine automatischen externen Intent-/file-/content-/javascript:-URLs.
- [x] 12 lokale JVM-Tests (Navigation, Unicode-Seiten, sichere Dateinamen, lokale HTTP-Quelle, keine Redirectfolge/Medienbody, Größengrenze) und 7 DOM-Mock-Fälle; Java-API-Typprüfung gegen offizielles Android-36.1-SDK. Keine APK-/Geräteprüfung behauptet.
- [x] #2 tatsächlicher Android-Debug-Build erfolgreich, 12 JUnit und sieben DOM-Prüfungen, App-ID, Version, SDK, Debug-Signatur und Prüfsumme geprüft.
- [x] Folgendes Signing-Paket: separate Release-Job-Bedingungen, vier vom Nutzer in GitHub eingetragene Secrets als einzige Signierquelle, nicht debuggable, Signaturvergleich mit Vorversion und direkter Download als Prerelease auf Development.
- [x] #3 signierter Release-Build und Assets/Prüfsummen/Signatur verifiziert, erster echter HTTPS-Seitenaufruf auf Andre's Android-Smartphone bestätigt.
- [x] Kompakte einzeilige Browserleiste nach Nutzerwunsch, Home/Adresse/+/Tab-Zähler/Hamburger-Menü; optionale ausgeblendete Leiste mit sichtbarer Rückkehr und Android-Zurück, kompakte Seitensuche nur auf Wunsch. Unveränderte WebView-/Streaming-/Sicherheitsgrundlage.
- [x] #4 stabil signiert und Update am Smartphone bestätigt; einzeilige Leiste, natives Menü und Aus-/Einblenden vom Nutzer getestet.
- [ ] Weitere Geräteprüfung: S22/Razr/Tablet, Querformat, große Systemschrift, Tastatur-Los, Tab-Anzahl/Wechsel/Schließen, alle Menüpunkte und HTML5-Vollbild, HTTP-/Fehlerhinweise.
- [ ] Echtes Android-Gerät: Start, WebView verfügbar, S22/Razr/Tablet Hoch-/Querformat, Eingabeprüfung, Tabs/Scrollposition, Download/Dateiwahl, HTML5-Vollbild, langsamere Geräte, Seitensuche, DOM/Raw/Console-Ansichten. WebView-Version und Testgerät erfassen, nicht pauschal Chrome-Geschwindigkeit behaupten.

## 2. Streaming-Spezialisierung
- [x] Optionales automatisches Wiederverbinden bei bestätigten HTTPS-Verbindungs-/Timeoutfehlern, pro Tab und nur im Vordergrund. Zwei begrenzte normale GET-Navigationen zur aktuellen Seite; Sicherheits-/Zugriffsfehler stoppen die Versuche, keine Quellenauswahl oder Umgehung.
- [ ] Echter Test mit eigener oder frei verfügbarer zulässiger HTTPS-Medienquelle und kontrolliert unterbrochener Netzwerkverbindung: AUS/EIN, Timer/Stopp, Maximalversuche, Tabwechsel/Schließen/App-Hintergrund, SSL/HTTP-/CORS-Block bleiben blockiert.
- [x] Opt-in HTTP-Medienkompatibilität auf dem aktuellen WebView-Tab, temporäre Herkunftszuordnung, sichtbare Warnung, Rücksetzung beim Herkunftswechsel/Navigation/SSL-Fehler. Standard strikt; TLS nie umgehen; offizieller WebView-Kompatibilitätsmodus, keine ausschließlich auf Medien oder Subresource-Hosts garantierte Filterung.
- [ ] Mit eigenen oder frei verfügbaren zulässigen Medienquellen echten HTTPS-/HTTP-Kompatibilitätstest durchführen (AUS/EIN, Warnung auch bei ausgeblendeter Leiste, Tabwechsel, Cross-Origin-Redirect; ungültige Zertifikate bleiben abgelehnt). Keine Garantie für Drittanbieter-Streams.
- [ ] Native Wiedergabe direkter, vom Nutzer ausgewählter MP4/HLS/DASH-/Audio-URLs mit bewährter Media3-Basis; separates Medienfenster, systemüblicher Tonfokus, Wiedergabefortsetzung, 4:3/16:9/Fit/Zoom, tatsächlich verfügbare Qualität/Codec.
- [ ] Sichtbare Medienerkennung für die gerade geöffnete Seite mit klarer Origin-/MIME-/Typangabe, nur ausdrücklich gewählte zulässige Medien, keine geschützten Inhalte extrahieren, keine DRM-/Paywall-/Anmeldeumgehung. Legitime DRM-Wiedergabe nur soweit die offizielle WebView/der Anbieter sie unterstützt; keine erfundene Unterstützung.
- [ ] Bild-in-Bild nur für unterstützte Medien/Android-Versionen, sicheres Fullscreen-/Back-Verhalten, Hintergrundwiedergabe auf ausdrücklichen Nutzerwunsch, Medienbenachrichtigung.
- [ ] Downloadverwaltung (Status, Pause/Abbruch soweit Android unterstützt, Verlauf, Datei öffnen über Systemchooser); bewusstes Speichern, keine automatischen Medien-Downloads. Import/Export und externe Player nur nach Nutzeraktion.
- [ ] Messbare Performance: kalter/warm gestarteter Browser, Zeit bis erste Seite, Speicher pro Tab, Video-Frames/CPU und Akku auf realem Smartphone/Tablet. Tab-Suspendierung und Wiederherstellung nur nach belastbaren Tests.

## 3. Development-Cockpit
- [x] Direkt erreichbarer lokaler Dev-Menüpunkt, DOM- und separater Quelltext klar unterscheidbar, echte Konsolenmeldungen, beschränkte Textsuche und Kopieren.
- [ ] Syntaxfarben, Zeilennummern, Suche mit Trefferposition/-Markierung, expliziter TXT-/HTML-Export über Dokumentauswahl und Warnung, dass Seitentext private Inhalte enthalten kann.
- [ ] DOM-Baum, Elementinspektor, CSS-/Layout-Informationen und gezielte Ansicht von Attributen im aktuell autorisierten Tab; keine unsichtbaren Cross-Origin-Frame-Dokumente, kein heimlicher Zugriff auf Passwortfelder oder Browser-Speicher.
- [ ] Seiteninformationen (Status, MIME, Navigation/Performance Timing, gefilterte Netzwerk-Metadaten soweit WebView öffentliche API bereitstellt; kein Versprechen, jeden ursprünglichen Response-Body abfangen zu können), strukturierte Konsolenfilter und Logs nur bewusst exportieren.
- [ ] Eigener ausdrücklicher lokaler JavaScript-Testmodus, nur in gewähltem Tab, keine unbekannte Seitenskripte ausführen/übernehmen; Remote-Debugging getrennt, standardmäßig **aus**. Kein Bridge-Objekt für beliebige Seiten.

## 4. Komfort, Datenschutz, Plattformen
- [x] Android-System-Autofill (EIN/AUS, standard EIN) für aktive normale HTTPS-WebView ohne Freigabe gemischter Inhalte oder erkannten Fehler; Systemdienststatus und Android-Einstellungen. Kein eigener Passwortspeicher, kein Kontoimport oder Passkey-Zusicherung; der Anbieter entscheidet. Live-DOM-Auszug blendet ausdrücklich sensible Formularfeldwerte aus.
- [x] Aufgeräumtes Hamburger-Menü: Startseiten-/Tab-/Medienkompatibilitäts-/Wiederverbindungsoptionen zentral in Einstellungen, Seiten-/Navigationsaktionen direkt erreichbar.
- [ ] Echte Autofill-Prüfung mit regulärem Testformular und Dummy-Daten: ausgewählter Google- oder anderer Android-Dienst, normale HTTPS-Seite, HTTP/Mixed/Sicherheitsfehler/Tabwechsel/Navigation, Android-Biometrie und dienstseitige Zustimmungsdialoge, Speichern/Ausfüllen nur durch Android-Dienst; kein Zugriff auf echte Nutzerpasswörter.
- [x] Zentrale Browser-Einstellungen für Startseite, letzte Tabs, Verlauf speichern, normale Cookies zulassen und getrennte bestätigte Löschaktionen: Verlauf (gespeicherte Liste + Vor-/Zurück), Cookies, Android-WebStorage, WebView-Cache. Lesezeichen/Tab-Adressen bleiben separat. Bei Cookie-/WebStorage-Löschung geladene Tabs anhalten, keine automatische Wiederöffnung. Drittanbieter-Cookies weiterhin aus.
- [ ] Echte Android-Geräteprüfung der Einstellungen, Persistenz, Login-Verhalten und Cookie-Löschcallback, WebStorage, Cache, angehaltene Tabs, Verlauf/Lesezeichen-Trennung, kleine Bildschirme. Inkognito und weitere WebStorage-/Service-Worker-API-Abdeckungen separat prüfen.
- [x] About-Menü mit tatsächlicher App-Version, Projektlink, Credits und vom Nutzer ausdrücklich zur öffentlichen Veröffentlichung freigegebenem gemeinsamen Entwicklerporträt. Lokales WebP-Asset, scrollbare native Darstellung.
- [x] #5: About-Porträt, Version 0.1.5 / Build 5, Credits und GitHub-Link sichtbar auf Smartphone per Nutzer-Screenshot bestätigt.
- [ ] About auf Tablet/Querformat prüfen (Scrollen, Schließen und GitHub-Link-Aktion).
- [x] Frei wählbare Startseite und lokale Tab-Wiederherstellung, abschaltbar (Standard EIN nach Nutzerwunsch); bis 100 URLs/Titel/Reihenfolge/aktive Position, inaktive Tabs erst bei Auswahl laden.
- [ ] Gerätetest: konfigurierte Startseite, Neustart mit mehreren Tabs und aktiver Position, kein Hintergrund-Prefetch, AUS löscht Session, externe Links, letzte Tabs explizit schließen. Zuletzt geschlossene Tabs und konfigurierbare Speicherprofile später.
- [ ] Lesezeichenordner und Import/Export, Verlaufssuche, Suchmaschinenwahl, weitere per-site Einstellungen, sichere Benachrichtigungs-/Webberechtigungsabfragen, optional isoliertes normales Arbeitsprofil.
- [ ] Echter privater Modus mit nachgewiesener Profil-/Cookie-/Storage-Trennung (gegebenenfalls separate WebView-Data-Directory-Prozesse oder unterstützte Profile API). Kein bloßer kosmetischer „Inkognito“-Schalter, der normale Cookies teilt oder private Daten im Verlauf hinterlässt.
- [x] Bestätigte getrennte Basis-Datenlöschung in den Browser-Einstellungen. Keine globale TLS-/Zertifikatsabschaltung, keine heimliche Datenübermittlung.
- [ ] Erweiterbares Berechtigungsmodell für Streaming und differenzierte Webseiteneinstellungen; vollständige profilbezogene Datenlöschung erst nach belastbarer Android-API-Prüfung.
- [ ] Sprachen, große Touch-Ziele, Barrierefreiheit, schmale Displays/Tablet/Querformat, Feinschliff der kompakten Toolbar nach Gerätetest. Windows-Standalone erst als getrennte Etappe (WebView2-Konzept prüfen). Rocky Browser TV bleibt separat.
- [ ] Eigene stabil signierte Prereleases und Updates mit gleicher Paket-/Zertifikatsidentität; keine Schlüsseldatei im Repo, kein Import alter RMC-/TV-Schlüssel ohne gesonderte Entscheidung. Main bleibt bis ausdrücklicher Freigabe unverändert.


### Downloadübersicht und Favoritenstruktur (Dev)
- [x] Eigene Download-IDs, Suche/Typfilter/Status/Größe/Fortschritt, ausdrücklich öffnen.
- [x] Entfernen aus Liste ohne Löschen, kein DownloadManager.remove().
- [x] Lokale Rocky-Ordner und Unterordner, Lesezeichen speichern/verschieben/entfernen, nur leere Ordner löschen; bisherige Einträge bleiben im Hauptordner.
- [x] Separater inaktiver Chrome-HTML-Import über Dateiauswahl, Ordnerpfade, Bestätigung vor Ersatz.
- [ ] Android-Gerätetest: Downloadfortschritt/Datei öffnen/Entfernen und Datei im Explorer noch vorhanden, Update mit vorhandenen Favoriten, verschachtelte Ordner/Neustart und echte Chrome-Exportdatei.
- [ ] Optional später: Bild-in-Bild für normale Videos nach abgestimmtem Umfang; keine direkte Google-Lesezeichensynchronisation zugesagt.

- [x] Favoritenlisten in Rocky und Chrome-Import kompakt nach Name (Domain als Ersatz), keine langen URLs in Listenzeilen. #11 Import/Ordneransicht von Andre am Gerät bestätigt; neue Darstellung nach Update testen.

### Browser-Komfort
- [x] Suchmaschine frei wählbar, persistent (Google / Bing / DuckDuckGo).
- [x] Alle Tabs nach Bestätigung schließen und leeren Tab öffnen.
- [x] Explizite Android-PiP-Funktion für normales HTTPS-Vollbild, Sicherheits-/Lebenszyklusgrenzen.
- [ ] Gerätetest Suchmaschine, Neustart nach Alle Tabs schließen, PiP-Eintritt/Zurück/Schließen sowie kein normales Hintergrund-Abspielen.
- [ ] Eigenständiger Privatmodus mit isolierter WebView-Sitzung und überprüfter Löschung; nur auf unterstützten Geräten.
- [ ] Download-Zielordner über Android-Speicherauswahl; Standard Downloads.

### Privates Fenster (getrennte Vorschau)
- [x] Eigenständiger, nicht exportierter Android-Prozess mit festem separatem WebView-Verzeichnis; Android 9+.
- [x] Vollständige unterstützte Browsing-Data-Löschung vor jeder neuen Sitzung und nach Schließen, keine Navigation vor Rückmeldung. Bei fehlender Funktion geschlossen bleiben.
- [x] Keine normale History/Tab/Favoriten/Cookie-Prefs; keine Downloads, Autofill, Dateiauswahl oder unsichere URLs; Screenshot-Schutz.
- [ ] Gerätetest mit getrennten Cookies und localStorage, normaler Login bleibt, privater Neustart ohne vorige Sitzung; Schließen/Home/Absturz und Prozessneustart.

### Download-Zielordner (lokale Storage Access Framework-Auswahl)
- [x] Standard-Downloadpfad unverändert; eigener lokaler Geräte-/SD-Ordner mit dauerhaftem explizitem URI-Grant.
- [x] DownloadManager-Zwischenspeicher, persistenter Transferauftrag mit ursprünglichem ausgewählten Ziel; Übertragung bei Browser-Vordergrund / nächstem Öffnen, Byte-/SHA-256-Verifikation und zielseitiger Öffnen-URI.
- [x] Kein Überschreiben vorhandener Dateien, keine Löschung beim Entfernen von Listenzeilen; reine interne Zwischendatei erst nach sicher bestätigter Datei-Übertragung entfernen.
- [ ] Gerätetest mit Standard und eigenem Ordner, Dateien nach Neustart/Listenentfernung verfügbar; Transferfehler, fehlende Berechtigung und Speichergrenzen prüfen.

### Pull-to-Refresh
- [x] Native einfingerige Abwärtsgeste am Seitenanfang, sichtbare Freigabegrenze und nur nach Loslassen; gleiche bestehende Neuladefunktion.
- [x] Lokale Einstellung (standardmäßig EIN), Gestenabbruch bei Quer-/Aufwärtsbewegung, Mehrfingerzoom, Tab-/Seitenwechsel, Vollbild/PiP oder Navigation im Gang.
- [ ] Echter Android-Test auf normaler Seite und seiteninternem Scroller, Fingerzoom, Video-Vollbild, Aus-/Einschalter.

- [x] Normale WebView-Cookies ausdrücklich nach Seitenladen und beim Verlassen speichern; parallele Anfragen zusammenfassen, kein automatisches Akzeptieren oder Umgehen der Webseite. Andre bestätigte Cookies EIN. [ ] Google-Auswahl (annehmen oder ablehnen) nach normalem Neustart sowie GitHub-Login am Gerät erneut prüfen.

### APK-Öffnen
- [x] Explizite Android-Paketinstallationsübergabe für fertige APK-Downloads, normale Quellfreigabe, Android-Standard-App statt erzwungener Programmauswahl und separate System-Installationsbestätigung.
- [ ] Gerätetest mit eigener signierter APK bei fehlender/erteilter Freigabe und Abbruch; Nicht-APK-Downloads prüfen.

### Desktopdarstellung und Originaldateinamen
- [x] Desktop-Tab: User-Agent plus breite Präsentation und optionaler nicht-mobiler Client Hint; Mobilmodus wiederherstellbar.
- [x] Downloadnamen ohne Zeitstempel bei neuen Dateien, nummerierte Konfliktnamen; Android-Speichergrenzen und Fehler sichtbar, vorhandene Dateien nicht gezielt überschreiben.
- [ ] Gerätetest Desktop/Mobil und Standard/eigener Downloadordner mit zweimal gleicher Datei, APK-Paketinstaller und Standard-App-Auswahl.

### Kompakte Tabs
- [x] Pro Tab eine nummerierte einzeilige kurze Namenszeile, aktive Markierung, rechtes X mit mindestens 48dp und scrollbarer Liste.
- [x] Bestehende Navigation, Bestätigung für alle Tabs schließen und Wiederherstellung unverändert.
- [ ] Gerätetest mit langen Titeln, mehreren und letztem Tab sowie großem Text.

### Externe Links als eigene App
- [x] Normale Rocky-MainActivity in eigenem Android-Task starten/reaktivieren (singleTask), keine Custom-Tab-Oberfläche. Vorhandene Link- und Tab-Verarbeitung unverändert.
- [ ] Gerätetest mit ChatGPT und anderen Apps im kalten/warmen Start, App-Wechsel, Privatmodus und PiP. Apps, die nicht an Android übergeben, bleiben außerhalb unserer Kontrolle.

### Adressvorschläge
- [x] Lokale Vorschläge aus bereits besuchten Seiten beim Tippen; bis sechs Treffer, Domain zuerst, Titel/Pfad, explizite Auswahl.
- [x] Kein Netz-Prefetch, keine fremden Konten, Verlauf AUS und Löschen respektiert; Privatmodus unverändert.
- [ ] Echter Gerätetest, insbesondere Tastatur/Scrollen/Verlauf-AUS.

- [x] Desktopmodus nach realem GitHub-Vergleich: alle Meta-Viewport-Tags während Parse und nach Laden, temporär frischer Reload, aktueller Menüstatus EIN/AUS, numerische lokale Seiteninfo.
- [ ] Echte Desktop-/Mobil-Layoutprüfung auf Gerät und Erhalt normaler Logins.

### Viele Tabs und native Desktop-Fläche
- [x] Sechs-Tab-Grenze auf 100 angehoben; persistente Tab-Reihenfolge und aktive Position vergrößert, inaktive älteste WebView wird erst bei Bedarf freigegeben (bis 12 geladene), Adressen bleiben erhalten.
- [x] #23 Adressvorschläge auf Andres Handy optisch bestätigt. Desktop-Diagnose zeigt trotz aktivem Desktop-UA tatsächlich 384 CSS-px, Desktop-CSS NEIN, Zoom 1.00. Native virtuelle Canvas mit 1280 dp Zielbreite und einheitlicher Verkleinerung statt Webseiten-Meta-Änderung; Android WebView useWideViewPort=false im Desktopmodus.
- [ ] Echter Gerätetest mit >6 und >12 Tabs, Neuladen alter Hintergrundtabs, Desktop-EIN/AUS mit GitHub und Bedienbarkeit/Zoom/Rotation/PiP. Native Maße in Seiteninfo prüfen.


### Open Source / weitere Vertriebswege
- [x] GPL-3.0-only für eigenen Rocky-Speed-Browser-Code, Lizenztext im Repo und als APK-Asset, separate Rechtehinweise.
- [ ] Uptodown: Konto und Store-Material, Datenschutzerklärung, signierte APK und Redaktionstest.
- [x] F-Droid: Nutzer erlaubt unveränderte Weitergabe des Entwicklerporträts mit Rocky und zugehörigem Quellcode. Separate Bildfreigabe in LICENSING.md und APK-Hinweisen; NonFreeAssets vorgesehen.
- [ ] F-Droid: transitive Lizenz-/Buildprüfung, NonFreeAssets-Metadaten und reproduzierbarer Build/Signatur-Updatepfad; tatsächliche Einreichung/Freigabe offen.
- [ ] Store-Veröffentlichung erst nach gesonderter Nutzerfreigabe.

- [x] Normaler Adressdialog: private IPv4-Geräte-Literale ohne Protokoll direkt HTTP; TLS und Privatfenster unverändert.
- [ ] Realer DBFM-Gerätetest und signierten automatischen Dev-Build bestätigen.

- [x] Uptodown-Vorbereitung: originales 512×512 Icon, GPL/Quellen/Notice-URLs und [Datenschutzerklärung](../PRIVACY.md) bereitgestellt, persönliche Kontaktdaten explizit bestätigt. Keine Store-Einreichung durch Assistent.
- [ ] Nutzer prüft Listing und Store-Review; F-Droid-Lizenz-/Build-Anforderungen separat.

- [x] F-Droid: DE/EN Fastlane-Metadaten, Original-Icon, gepinnter Build-Rezeptentwurf und Antragsentwurf in [FDROID.md](FDROID.md).
- [ ] Neutrale Screenshots, unabhängiger Rebuild/Signaturvergleich, transitive Lizenz- und Buildserverprüfung; stabile maschinenlesbare Release-Versionierung für automatische Updates. Kein Antrag abgeschickt.

- [x] Gradle 9.6.0 versions-/checksumgepinnt für F-Droid-Runner; 16 statisch deklarierte Maven-POMs Apache-2.0, siehe [DEPENDENCIES.md](fdroid/DEPENDENCIES.md). Unabhängiger Builder und tatsächlich aufgelöste Artefakte noch nicht verifiziert.

- [x] F-Droid: drei echte neutrale Nutzer-Screenshots (Startseite, Tabs, Menü) für DE/EN Fastlane, 955×2048 JPEG unverändert; tatsächlichen Candidate-Tag mit Screenshots nach CI verifizieren.

## 31.12.2026 – Gedrückthalten-Kontextmenü
- [x] Normale Links und Bilder: explizite Download-Auswahl neben Öffnen/Kopieren, beide Ziele bei verlinkten Bildern separat. Vorhandener DownloadManager-/SAF-Pfad mit Bestätigung und Kollisionsschutz wiederverwendet; kein zusätzlicher Netzabruf durch das Menü, keine übergebenen Login-Cookies.
- [ ] Automatischer Dev-CI-Build mit acht neuen Policy-Tests, signierte APK prüfen; echter Android-Test (Bild, Link, verlinktes Bild, Text markieren, Desktopmodus, eigener Downloadordner, privates Fenster) offen. Data-/Blob-Downloads bleiben außerhalb des Pakets.

## 31.12.2026 – Downloads: echte Live-Statusanzeige
- [x] #31 tatsächlich grün und ausgeliefert. Große Downloads im Alltag; Nutzer fragte nach Resume bei Android STATUS_PAUSED.
- [x] DownloadManager-Status/Gründe, Bytes, Prozent, Zeitstempel; Live-Dialog im Vordergrund, workergebundene Abfrage, Such-/Scroll-Erhalt. Aktive Downloads nicht mehr ausblenden, frühere aktive IDs explizit wieder anzeigen, Android-Downloadansicht öffnen. Keine Datei-/Auftragslöschung, keine Änderungen an Übertragung oder Rechten.
- [ ] #32 CI und echter Gerätetest mit großen Downloads und Netzpause. Echter Pause-/Resume-Handler nur mit eigenem sicheren Range-Backend als späteres Paket (nach Nutzerentscheidung); Android-Systemdienst hat keine öffentliche Resume-Methode.

## 31.12.2026 – Suchergebnisse / Android-App-Links (Standardbrowser)
- [x] Screenshot: Google-Suchergebnis HBO Max, Meldung „Externes Protokoll nicht automatisch geöffnet“. Bestehender WebView-Callback blockiert sämtliche Nicht-HTTP(S)-Navigationen; konkreter URI-Typ am Gerät noch nicht erfasst.
- [x] Begrenzte Auswertung dokumentierter `intent://`-Webalternativen (`S.browser_fallback_url`, ausdrücklich `scheme=https`); nur nach bestätigter aktiver Hauptframe-Geste/Redirect, Zielhost im Dialog, normaler HTTPS-Navigationspfad. Kein Intent-Dispatch und keine TLS-/HTTP-/Privatmodus-Änderung.
- [ ] Automatische Dev-CI prüfen (6 zusätzliche Policy-Tests); Gerät: Google organische und gesponserte Links, HBO Max, Abbrechen, Links ohne HTTPS-Alternative. Wenn weiterhin blockiert, URI-Schema sicher ermitteln (keine Zugangsdaten/Token erfassen). Gecko-Paket separat.

## 31.12.2026 – #34 Gerätetest: HTTPS-Links und Desktop-Grafik
- [x] Nutzer zeigt neue Meldung `(https)` bei Google/HBO Max: kein Intent-Schema; BrowserPolicy verwarf eine HTTPS-Adresse vor Chromium-Navigation. Der konkrete Auslöser (Länge/Java-URI-Grammatik) ist nicht erfasst. GitHub-Desktop-Screenshots zeigen fehlende rechteckige Kacheln beim Scrollen.
- [x] Separate Engine-Origin-Policy: bis 128 KiB ausschließlich HTTP(S), strenge Authority-Prüfung, keine Steuerzeichen/Rückstriche/Userinfo, Browser lässt Originalrequest durch; keine Änderung strenger Eingabe-, Speicher-, Rohabruf- und Downloadregeln. HTTP-Warnung auch für lange Engine-URLs.
- [x] Desktop mit nativer WebView-Größe statt übergroßer transformierter Zeichenfläche, Desktop-UA/Hints unverändert, WebView-native breite Ansicht plus initialer Zoomhinweis. 1280 CSS-px sind kein garantiertes Layout; native Seitenauswertung hat Vorrang.
- [ ] CI (+4 JVM-Tests, 6 Desktop-Skalierungsfälle ersetzt), Gerätetest Google/HBO Max und normale Treffer; Desktop GitHub scrollen, zoomen, Tabs wechseln, drehen und zurück auf mobil; tatsächliche CSS-Breite prüfen.


## 31.12.2026 – #35 Gerätefeedback: Desktop-Breite ohne Kachelausfälle
- [x] André bestätigt: kein Flackern im Mobilmodus und in #35 bei Desktop EIN, aber GitHub zeigt mobilähnliches Layout. #35-Praxistest für Desktop-Breite fehlgeschlagen.
- [x] Chrome/Chromium: [Commit 5252baa](https://chromium.googlesource.com/chromium/src/+/5252baa9fbff3f1ffda51a4390cdf43070af22d7) und [WebContentsImpl](https://chromium.googlesource.com/chromium/src/+/59e82081e7a9a3abba39a771fbcd301d34412649/content/browser/web_contents/web_contents_impl.cc) deaktivieren die mobile Viewport-Meta-Auswertung bei Desktop-Anforderung. [Android-WebView AwSettings](https://chromium.googlesource.com/chromium/src/+/d71e2872f0b39a042707e7ea8c73099b05bf33b3/android_webview/browser/aw_settings.cc) aktiviert sie fest; [WebSettings](https://developer.android.com/reference/android/webkit/WebSettings#setUseWideViewPort(boolean)) bietet keinen unabhängigen Schalter für WideViewport ohne Meta. [GeckoSessionSettings](https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoSessionSettings.html) bietet einen nativen Desktop-Viewport mit 980 CSS-px, den unser Gecko-Paket bereits verwendet.
- [x] Andere WebView-Browser geprüft: [EinkBro WebViewConfigApplier](https://github.com/plateaukao/einkbro/blob/ff75fb3435a4b8cdc6e800dd834320bea2bb4d17/app/src/main/java/info/plateaukao/einkbro/view/WebViewConfigApplier.kt) und [FOSS Browser-Fork NinjaWebView](https://github.com/tusch001/browser/blob/23dd7e29e004d17852be711d50696573511b65cc/app/src/main/java/de/baumann/browser/view/NinjaWebView.java) schalten UA und native Viewport-/Overview-Optionen; keine echte Chrome-interne Meta-Abschaltung im geprüften Pfad. Keine Fremdcode-Übernahme.
- [x] Eigene begrenzte Dokumentstart-Viewport-Anpassung für normale Desktop-Tabs (1280 CSS-px), tatsächliche native WebView-Fläche behalten. Keine Mobil-, Privatfenster-, Gecko-, TLS- oder Netzwerkänderung.
- [x] #36 CI (Run 53028588163): 163 JVM-Tests, 9 DOM-Snapshot-Mocks und neue Viewport-Mocks grün; signierte APK, unveränderte Signatur und Release-Prüfsummen geprüft und zugestellt.
- [ ] Gerät GitHub Desktop-Breakpoint/Seiteninfo, Scrollen, Zoom, Tabwechsel, Seitenwechsel, Desktop AUS, Google-Treffer; Vergleich FOSS Browser und EinkBro am selben Gerät. Bei Fehlschlag tatsächliche Breite/Zoom dokumentieren; keine Rückkehr zum großen Hardware-Canvas.


## Geplante Idee – integrierter Werbe- und Trackerblocker (31.12.2026)
- [x] Andre gefällt die einfache Filterlisten-Auswahl im FOSS Browser (Standard, Strikt, Klassisch, eigene URL). Inspiration, keine Fremdcode-Übernahme.
- [ ] Für Rocky Speed und Rocky Gecko zunächst AUS / Standard / Strikt sowie Ausnahme für die aktuelle Website. Einstellbar, keine Werbung im eigenen Browser, keine systemweite VPN-/DNS-Änderung. Klassische Liste und eigene HTTPS-Listen als spätere Option prüfen.
- [ ] Offene Quellcode-Vorbilder und getrennte Implementierungswege prüfen: WebView-Request-Filter bzw. offiziell unterstützte Gecko-Schnittstellen. HaGeZi Light/Pro und StevenBlack Unified als Kandidaten; exakte Listentypen, Quellen, Lizenz/Attribution, Updates, Ressourcenverbrauch und Datenschutz vor Integration verifizieren. Kein ungefragtes Kopieren. Filterdaten lokal, keine Weitergabe von besuchten URLs, keine Zertifikats-/TLS-Umgehung.
- [ ] Vor Auslieferung deterministische Filtertests, Fehler-/Update-Verhalten, Ein-/Ausschalten, Seitenausnahmen, Anmeldungen/Bezahlseiten/Streaming prüfen. Nicht versprechen, jede Videowerbung zu blockieren. Fehlerhafte Liste darf reguläre Navigation nicht lahmlegen. Desktop-Stabilität und bestehende Gecko-Praxistests zuerst.

## 31.12.2026 – #36 Praxisfeedback: Desktop dauerhaft merken
- [x] Andre bestätigt flüssige Desktop-Darstellung, keine Blockbildung mehr. Folge-Unterlinks (GitHub-Dashboard → Galaxy OS) fallen jedoch in die alte Ansicht zurück. Nutzer will Desktop auch nach direkt eingegebener anderer Domain (github.com → gmx.de) bis ausdrücklich AUS.
- [x] #36 beendet die Viewport-Beobachtung bei DOMContentLoaded; klientseitig neu gesetzte Metadaten konnten damit durchrutschen (plausible Codeursache, genaue Navigation am Gerät noch nicht instrumentiert). #37 hält schmalen Head-/Dokumentrahmen-Beobachter ereignisgesteuert aktiv, begrenzt auf 12 Änderungen/2s, pausiert bei Konflikten; native History-/Finish-Callbacks gleichen idempotent ab, ohne Reload. Aus-Modus entfernt Registrierung und beendet bisherigen Beobachter, versucht lokale Metadaten wiederherzustellen. Kein großer Canvas; keine Änderung an GPU/TLS/Netz/Gecko.
- [x] Desktop-Einstellung beim Home-Aufruf, Parken/Bereinigen der Renderer und neuen Adressen behalten. Pro Tab persistiert, auch für leere Tabs, alte Daten default AUS; neue Tabs verwenden zuletzt ausdrücklich gewählten lokalen Default. Toggle auch auf Home-Anzeige möglich, Tab-Session-Löschen löscht nur Tab-Zustand, nicht allgemeine Einstellung. Privatmodus unverändert.
- [x] #37 Dev-CI (Run 53032235209): 166 JVM-Tests, 9 DOM-Snapshot-Mocks und erweiterte Viewport-Mocks grün; signierte APK und Prüfsummen bestätigt.
- [x] Praxistest #37, 31.12.2026 22:17 MEZ: André bestätigt keine Blockbildung und Desktop EIN bleibt auch nach App-Neustart erhalten. Bug aus seiner Sicht behoben.
- [ ] Noch nicht einzeln bestätigt: vollständige Geräte-Regressionsmatrix (Tabwechsel, Zurück/Vor, Home, AUS). [x] Google/HBO-Max-Suchresultat: André bestätigt am 31.12.2026 um 22:27 MEZ, dass exakt dieselbe Google-Suche und der zuvor blockierte Link jetzt zur echten HBO-Max-Webseite führen. Keine Garantie für jede Website.
- [ ] Uptodown-Update auf signierte 0.1.37 vom Entwickler am 31.12.2026 22:27 MEZ eingereicht; Store-Freigabe noch offen. Gecko wieder im Vordergrund.
