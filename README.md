# Rocky Speed Browser

**Web. Streaming. Development.**
Ein eigenständiger, schlanker Android-Browser für Smartphone und Tablet, mit der vertrauten schwarz-blauen Oberfläche von Rocky Media Center und direkt erreichbaren Entwicklungswerkzeugen.

Rocky Speed Browser ist ein separates Projekt. Rocky Media Center und Rocky Browser TV behalten ihre eigenen Apps, App-IDs, Daten und Entwicklungszweige.

## Open Source

Die eigenen Programmquellen von Rocky Speed Browser stehen unter **GNU GPL-3.0-only** ([Lizenztext](LICENSE)). Die exakten Quellstände und Buildskripte gehören zu den GitHub-Release-Tags. Drittanbieterbestandteile behalten ihre eigenen Lizenzbedingungen; für das Entwicklerporträt gilt die separate Erlaubnis zur unveränderten Weitergabe mit der App und ihrem zugehörigen Quellcode, siehe [Lizenz- und Rechtehinweise](docs/LICENSING.md). Für F-Droid ist NonFreeAssets vorgesehen; die Einreichung dort ist noch offen. Uptodown: [0.1.26 veröffentlicht](https://rocky-speed-browser.en.uptodown.com/android) (31.12.2026).

F-Droid-Aufnahme: [Build-Anleitung, Metadaten und Antragsentwurf](docs/FDROID.md). Noch nicht eingereicht oder unabhängig durch F-Droid gebaut.

## Erste Testetappe

- Kompakte Android-Browserleiste (Home, Adresse/Suche, neuer Tab, Tab-Zähler, Hamburger-Menü) in einer Zeile. Vor-/Zurück, Neu laden/Stopp und bis zu 100 lokale Tabs (maximal zwölf gleichzeitig geladene WebViews). Adressen mit Tastatur-„Los“ oder Menü absenden; die Leiste kann für die Webseitenansicht ausgeblendet und mit dem Pfeil unten rechts oder Android-Zurück wieder angezeigt werden. HTTP- und Fehlerhinweise bleiben sichtbar.
- Frei wählbare **Startseite** (aktuelle Seite, eigene HTTP(S)-Adresse oder Rocky-Startseite). „Letzte Tabs merken“ ist standardmäßig EIN und kann ausgeschaltet werden. Beim nächsten Start werden bis zu 100 Tab-Adressen, Titel, Reihenfolge und der ausgewählte Tab lokal wiederhergestellt; zunächst wird nur der aktive Tab geladen. Keine gespeicherte POST-Anfrage, Formularwerte, In-Tab-Historie oder unsichere Medienfreigabe. Ausschalten löscht nur die gespeicherten Tabs.
- Lesezeichen und Verlauf lokal speichern, Einträge verwalten; keine Telemetrie, keine Synchronisierung, keine automatische Adressvorschlag-Anfrage.
- **Browser-Einstellungen**: Startseite, Tab-Wiederherstellung, Verlauf speichern (EIN/AUS), reguläre Cookies zulassen (EIN/AUS; Drittanbieter-Cookies bleiben aus), System-Autofill (EIN/AUS), HTTP-Medienkompatibilität und Wiederverbinden pro Tab, getrennte bestätigte Löschaktionen für Verlauf, Cookies, Android-WebStorage und WebView-Cache. Lesezeichen und gespeicherte Tab-Adressen bleiben erhalten. Cookies und Webseitenspeicher löschen hält zuvor geladene Seiten an; sie lassen sich bewusst erneut öffnen. Keine Inkognito-Garantie; gespeicherte Tab-Adressen und bestehende Site-Daten werden durch Abschalten der Verlaufsliste nicht automatisch gelöscht.
- Standard-HTTPS für eingegebene Domains und öffentliche IPs; im normalen Fenster werden direkt eingegebene private IPv4-Adressen (z. B. 192.168.4.1 ohne Protokoll) als HTTP-Geräteadresse geöffnet. Explizite HTTP- und HTTPS-Adressen bleiben unverändert, HTTP mit sichtbarem Hinweis. Kein automatischer HTTPS→HTTP-Fallback; Privatfenster bleibt HTTPS-only. WebView-Zertifikatsfehler werden immer abgewiesen. Gemischte Inhalte sind standardmäßig blockiert; optional lässt sich die begrenzte Android-WebView-HTTP-Medienkompatibilität für den aktuellen Tab nach einem Warnhinweis aktivieren.
- **HTTP-Medienkompatibilität**: nur nach ausdrücklicher Bestätigung für die aktuell geladene HTTPS-Herkunft im Tab, sichtbarer Warnhinweis auch bei ausgeblendeter Leiste. Beim beobachteten Herkunftswechsel, direkter Navigation, Vor-/Zurück, SSL-Fehler, Home/Tab-Ende wieder AUS. Der WebView-Kompatibilitätsmodus kann bestimmte gemischte Inhalte zulassen, ist keine strikte Medien-/Host-Whitelist und keine Garantie für jeden Stream. Nicht für Logins, Zahlungen oder vertrauliche Eingaben nutzen. Kein Ignorieren von Zertifikaten oder Umgehen von Zugangsbeschränkungen.
- **Automatisch wiederverbinden** (pro Tab, standardmäßig AUS): bei einem von WebView gemeldeten Verbindungs-/Timeoutfehler der HTTPS-Seite oder bestimmter HTTPS-Mediendateien maximal zwei normale GET-Navigationen zur aktuellen Seite nach 3 bzw. 10 Sekunden. Kein Abruf alternativer Stream-URLs, keine Wiederholung von HTTP-/Mixed-Content-/Zertifikats-/Zugriffsfehlern, keine Hintergrundabrufe. Der Anbieter muss die Quelle selbst bereitstellen; nicht jeder Webplayer-Fehler ist über WebView erkennbar.
- **Passwortmanager / Android-Autofill**: Nutzung des in Android gewählten Systemdienstes (z. B. Google Passwortmanager) für den ausgewählten, fertig geladenen normalen HTTPS-Tab ohne aktive Medienkompatibilität oder Sicherheitsfehler. Der Anbieter entscheidet selbst, ob er Eingabefelder und Anmeldedaten anbietet oder speichert. Kein eigener Passwortspeicher oder Passwortimport, keine Google-Konto-Schnittstelle, keine Zusage für alle Websites oder Passkeys. Die Eingabe der Browseradresse/Suche wird nicht für Passwort-Autofill angeboten.
- HTML5-Wiedergabe mit einem eigenen Vollbild-Container, Rückweg über Zurück, Display während der Vollbildwiedergabe aktiv. Desktop-/Mobilmodus pro Tab.
- Seitensuche, Links teilen, bewusstes Öffnen eines Links in einem neuen Tab, explizite Android-Dateiauswahl und Downloadbestätigung.
- Entwicklerwerkzeuge **`</> Developer Tools`**, direkt im Hamburger-Menü erreichbar:
  - **Aktuelles DOM**: Struktur der bereits gerenderten Seite als begrenzter, lesbarer HTML-Text. Werte ausdrücklich sensibler Formularfelder (Passwort, Benutzername mit Autocomplete, Einmalcode) sind im Live-DOM-Auszug ausgeblendet; keine Live-Feldwerte abfragen. Andere Seiteninhalte können dennoch privat sein.
  - **Server-Quelltext**: ausdrücklich neu ausgeführter GET-Abruf, ohne Weitergabe von WebView-Login-Cookies; keine Behauptung, dass dies die ursprüngliche Antwort der vorigen Navigation sei.
  - **JavaScript-Konsole**: maximal 100 gepufferte Meldungen des Tabs seit dem letzten Navigationsstart, einschließlich möglicher Frames. Nur im Arbeitsspeicher.
  - Seiteninfo, paginierte Quelltextanzeige, Textsuche und bewusstes Kopieren.
- Keine Android-Entwickleroptionen und keine USB-Debugging-Freigabe für diese lokalen Ansichten erforderlich. Remote-WebView-Debugging bleibt aus.

- **Über Rocky Speed Browser** im Menü: gemeinsames Entwicklerporträt, installierte App-Version/Buildnummer, Credits und GitHub-Projektlink. Das Bild ist lokal in der APK enthalten.

## Technische Grundlage

- Native Android-Views und die Chromium-basierte **Android System WebView**, nicht eine eigene Kopie von Chrome oder eine neue Browser-Engine.
- Android 8 (API 26) aufwärts, erste Testversion für Mobilgeräte. Unterstützte Webseiten, Codecs, geschützte Wiedergabe und tatsächliche Performance hängen von der installierten WebView und dem Gerät ab.
- Bis zu 100 Tabs; neue leere Tabs erzeugen erst bei tatsächlicher Navigation eine WebView. Bei mehr als zwölf geladenen Seiten wird der älteste inaktive Renderer freigegeben; seine Tab-Adresse und sein Titel bleiben erhalten (◷). Antippen lädt ihn neu; nicht abgesendete Formulare oder laufende Hintergrundmedien können dabei verloren gehen. Keine künstliche Hintergrund-Vorabnavigation. Begrenzte lokale Historie, Quelltext-, Konsolen- und DOM-Daten.
- Eigene Paket-ID: `de.firetvstick2k2.rockyspeedbrowser`.
- Keine Browser-Zertifikat-Umgehung, keine DRM-Umgehung, kein automatisches Ausführen fremder App-Intents.

## Entwicklungsstand

Die stabil signierte Test-APK #9 (0.1.9) ist erfolgreich gebaut; die einzeilige Browserleiste, Aus-/Einblenden und About-Ansicht mit Entwicklerporträt wurden am Android-Gerät bestätigt. HTTP-Medienkompatibilität, frei wählbare Startseite, lokale Tab-Wiederherstellung, begrenzte Wiederverbindung und zentrale Datenschutz-Einstellungen sind integriert. Die optionale System-Autofill-Anbindung und das aufgeräumte Menü sind auf `development` vorbereitet; konkrete Geräte-/Wiedergabe-/Datenschutztests bleiben offen. Erfolgreiche Development-Builds werden nach den Pflichtprüfungen als **signierte [Test-Releases mit direkter APK](https://github.com/music4ever2026-collab/Rocky-Speed-Browser/releases)** veröffentlicht. Eine früher installierte Debug-APK mit anderer Signatur lässt sich nicht darüber aktualisieren; die signierte Version ist die Basis für künftige Updates. Main bleibt bis ausdrücklicher Freigabe unverändert.

[Roadmap und Testplan](docs/ROADMAP.md) · [Technische Übergabe](docs/HANDOFF.md)

## Danke

Entwickelt gemeinsam von Andre und Robo-Rocky. Danke an die Android- und Chromium/WebView-Entwickler sowie an die Open-Source-Projekte, auf denen die Android-Werkzeuge aufbauen. Der begrenzte DOM-Serializer entsteht aus unserem eigenen Rocky Media Center, die Browser-App bleibt eigenständig.


### Downloads und Favoritenordner
- Bild oder Link auf einer normalen Webseite gedrückt halten: **Bild herunterladen** bzw. **Link herunterladen** (zusätzlich in neuem Tab öffnen und Adresse kopieren). Bei einem verlinkten Bild stehen Bildquelle und Linkziel getrennt zur Auswahl. HTTP(S)-Adressen verwenden die bestehende Downloadbestätigung und den gewählten Zielordner; keine WebView-Anmeldedaten werden weitergegeben. Inline-Data-/Blob-Bilder sind noch nicht unterstützt. Textmarkierung und der isolierte Privatmodus bleiben unverändert. Gerätetest offen.
- ☰ → Downloads zeigt die ab dieser Version vom Browser gestarteten Downloads mit tatsächlichem Android-DownloadManager-Status, Größe/Fortschritt, Suche und Filtern. „Aktualisieren“ liest den aktuellen Stand. Fertige Dateien nur auf ausdrücklichen Klick über Android öffnen; „Nur aus Liste entfernen“ löscht keine Datei und bricht keinen laufenden Download ab. Die letzten 200 Browser-IDs werden lokal gespeichert, keine Quell-URLs oder Login-Cookies. Für die Dateiverwaltung bleibt Rocky Explorer zuständig.
- ☰ → Lesezeichen → Rocky-Favoriten: eigene Ordner/Unterordner anlegen, beim Speichern den Ordner auswählen, vorhandene Einträge öffnen, verschieben oder entfernen. Leere Ordner lassen sich löschen. Bereits vorhandene Lesezeichen bleiben im Hauptordner. Maximal 128 Rocky-Lesezeichen, 64 Ordner und 8 Ebenen.
- Separater Bereich „Importierte Chrome-Favoriten“: die offiziell exportierte UTF-8-HTML-Datei über Androids Dateiauswahl auswählen (max. 2 MB, 512 HTTP(S)-Lesezeichen, 8 Ordner-Ebenen). Verknüpfungen nach Ordnerstruktur, keine Ausführung von HTML, kein automatisches Laden, kein Zugriff auf Google-Konto, keine Live-Synchronisation. Erneuter Import ersetzt nur nach Bestätigung die Chrome-Liste, nicht Rocky-Favoriten. Leere Chrome-Ordner ohne Lesezeichen werden nicht übernommen; unzulässige URLs werden ignoriert. [Chrome-Export-Anleitung](https://support.google.com/chrome/answer/96816?hl=de).

Favoritenlisten (Rocky und Chrome-Import) zeigen nur den gespeicherten Namen, ersatzweise die Domain. Vollständige URLs bleiben unverändert gespeichert und werden wie bisher beim Öffnen verwendet.

### Suchmaschine, Tabs und Bild-in-Bild
- ☰ → Einstellungen → Suchmaschine: Google (Standard), Bing oder DuckDuckGo. Nur explizit abgeschickte Suchtexte gehen an den gewählten Anbieter; direkte Adressen bleiben unverändert.
- Tab-Zähler → Alle Tabs schließen: nach Bestätigung bleiben keine alten Tabs offen, ein neuer leerer Tab wird angezeigt. Favoriten, Verlauf, Cookies und Startseiten-Einstellung bleiben bestehen.
- Bei normalem HTTPS-HTML5-Video im Vollbild erscheint auf Android-Geräten mit PiP-Unterstützung oben rechts ein Bild-in-Bild-Knopf. Tippen öffnet das Android-Systemfenster über anderen Apps; keine automatische Wiedergabe im Hintergrund, keine Medien-URLs extrahiert, keine Sicherheitsausnahmen. Die Wiedergabe hängt vom WebView und Anbieter ab; zum gleichen Browser zurückkehren über das Systemfenster. Gerätetest offen.

### Privates Fenster (Vorschau)
☰ → Privates Fenster. Android 9+ mit aktueller Android System WebView, welche die vollständige Browsing-Data-Löschfunktion unterstützt. Der nicht exportierte, getrennte private Prozess hat eigenen WebView-Speicher; die normale Browser-Historie, Tabs, Cookies, Favoriten und der normale Passwortmanager werden nicht übernommen. Es steht ein HTTPS-Fenster mit der gewählten Suchmaschine zur Verfügung. Beim Schließen oder Verlassen des Fensters wird die private Sitzung beendet und der eigene Webspeicher (inkl. Cookies, Cache, JavaScript-Speicher und Service Worker) über AndroidX WebKit bereinigt; vor jedem Start erneut. Bei Prozessabbruch kann bis zum nächsten Start private Sitzungsdata auf dem Gerät verbleiben. Der Privatmodus ist kein VPN, schützt nicht vor Webseiten oder Netzbetreibern und verspricht keine forensische Datenlöschung. Keine Downloads, Dateiauswahl, Autofill, externe App-Links, Mixed-Content-Freigaben oder Developer Tools im Privatfenster. Gerätetest offen.

### Download-Zielordner
☰ → Einstellungen → Download-Zielordner (oder Downloads → Zielordner). Standard ist Androids Downloads-Ordner auf Android 10+, auf Android 8/9 weiterhin der App-Downloadordner ohne zusätzliche Rechte. Ein eigener lokaler Ordner (interner Speicher/SD-Karte, soweit Androids Dateiauswahl diesen freigibt) lässt sich dauerhaft auswählen. Android 11+ sperrt bestimmte Ordner in der Systemauswahl, etwa Speicherwurzeln und Android/data; kein Umgehen dieser Schutzregeln. Der DownloadManager lädt zunächst in eine app-eigene Zwischendatei. Wenn Rocky geöffnet ist, überträgt er den fertigen Download automatisch in den gewählten Ordner; bei geschlossenem Rocky nach erneutem Öffnen. Größe und SHA-256 werden vor und nach Umbenennen geprüft; benötigt während der Übergabe zusätzlichen freien Speicher. Keine schon vorhandene Datei wird absichtlich überschrieben, bei Fehler bleibt der Download im Zwischenspeicher und kann geöffnet oder erneut übertragen werden. Nach einem Prozessabbruch kann eine eigene .rocky-part-Datei zurückbleiben; die Übergabe wird dann als fehlgeschlagen angezeigt, Wiederholung ausdrücklich auswählen. Nach bestätigter Übergabe darf ausschließlich die app-eigene geprüfte Zwischendatei entfernt werden. Entfernen eines Listeneintrags löscht nie die Zieldatei und bricht keinen Download ab. Keine Cloud-Ordner oder allgemeinen Speicherrechte. Gerätetest offen.

### Herunterziehen zum Aktualisieren
In normalen Webseiten ganz zum Anfang scrollen, mit einem Finger deutlich nach unten ziehen und bei „Loslassen zum Aktualisieren“ loslassen. Die Wischgeste nutzt dieselbe bestehende Neuladen-Funktion wie das Menü, keine Zusatzbibliothek. Querbewegung, Mehrfinger-Zoom, ein mitten auf der Seite begonnener Scrollvorgang, Seitenwechsel, laufender Ladevorgang, Suchleiste oder Videovollbild lösen das Neuladen nicht aus. Eigene Web-Scrollbereiche dürfen ihre Touch-Gesten beanspruchen; die Menüfunktion bleibt jederzeit erreichbar. Unter Einstellungen → Herunterziehen zum Aktualisieren abschaltbar, standardmäßig EIN (normaler Browser). Gerätetest offen.

Cookie-Persistenz im normalen Browser: Bei erlaubten Cookies wird der bestehende Android-WebView-Cookie-Speicher nach erfolgreichem Seitenladen und beim Verlassen auf einem Hintergrundthread gespeichert. Rocky erzeugt keine Einwilligungs-Cookies, akzeptiert keine Banner automatisch, ändert keine Ablaufzeiten und lässt Drittanbieter-Cookies weiterhin blockiert. Die Entscheidung der Webseite und deren Cookie-Lebensdauer bleiben maßgeblich; der isolierte Privatmodus ist unverändert.

### Externe Links
Wird ein HTTP(S)-Link von Android an Rocky übergeben, startet oder reaktiviert Android die vollständige Rocky-App im eigenen Task statt im Fenster der aufrufenden App. Bestehende Tabs werden wie bisher verwendet bzw. wiederhergestellt, und über die App-Übersicht kann zur ursprünglichen App gewechselt werden. Eigene In-App-WebViews anderer Apps kann Rocky nicht steuern. Gerätetest offen.

### Adressvorschläge
Beim Tippen in die Adressleiste zeigt Rocky bis zu sechs passende, bereits besuchte HTTP(S)-Seiten aus dem lokalen Verlauf an. Domainpräfixe stehen zuerst, auch ohne „www.“; Seitentitel und Pfade sind ebenfalls durchsuchbar. Erst Tippen auf einen Treffer öffnet die gespeicherte Adresse, normale Suche erfolgt weiterhin erst beim Absenden. Kein Netzabruf von Vorschlägen. Bei „Verlauf speichern: AUS“ werden keine Verlaufsvorschläge gezeigt; Privatmodus unverändert. Trefferliste von Andre am Handy bestätigt; Auswahl-, Verlauf-AUS- und Löschtests separat.

### Desktop-Modus
Der Menüpunkt zeigt „Desktop-Modus: EIN/AUS“ pro Tab. Umschalten lädt die Seite erneut, ohne Cookies oder Anmeldedaten zu löschen. Die WebView bleibt in tatsächlicher Bildschirmgröße, Hardwarebeschleunigung und native Zoomgesten bleiben aktiv. Chrome ignoriert im Desktop-Modus die mobile Viewport-Vorgabe; Android WebView bietet hierfür keine gleichwertige öffentliche Einstellung. Deshalb setzt Rocky bei unterstütztem AndroidX-Dokumentstart die Viewport-Metadaten der HTML-Hauptseite auf 1280 CSS-Pixel, bevor bzw. während der Kopf der Seite geparst wird. Nur bei explizitem Desktop-Modus, nur HTTP(S), begrenzte Beobachtung ohne Brücke, Netzwerk, Zugriff auf Formularwerte oder gespeicherte Daten. Beim Ausschalten wird die Dokumentstart-Registrierung entfernt und die Originalseite erneut geladen. Wenn die API fehlt, gilt der native Zoomhinweis, mit entsprechender Meldung. Die tatsächliche Layoutbreite unter Developer Tools → Seiteninfo und die flackerfreie Darstellung müssen am Gerät geprüft werden. Keine Garantie für jede Website oder gleichwertige Chrome-Engine-Einstellungen.


## Datenschutz / Privacy
[Datenschutzerklärung (Deutsch / English)](PRIVACY.md) – Informationen über lokale Browserdaten, Websites, Suchmaschinen, Systemdienste und Entwicklerkontakt.

### Downloads – Live-Status
Rocky nutzt den Android-DownloadManager für die Übertragung. In Menü → Downloads werden laufende Aufträge alle 1,5 Sekunden im Vordergrund aktualisiert, inklusive geladener Größe, Gesamtgröße und Prozent, falls bekannt. Bei Pause wird der Android-Wartegrund angezeigt (Netz, WLAN oder Wiederholungsversuch); Android verwaltet die automatische Fortsetzung, ein manueller Fortsetzen-Befehl ist nicht Teil seiner öffentlichen API. Die native Benachrichtigung wird vom System gestaltet. Laufende Aufträge lassen sich nicht mehr versehentlich ausblenden; bereits ausgeblendete laufende Aufträge kann „Laufende wieder anzeigen“ wieder in Rocky aufnehmen. „Android-Downloads“ öffnet die Systemansicht, sofern das Gerät sie anbietet. Entfernen aus der Liste löscht weiterhin keine Dateien. Eigene lokale Zielordner und geprüfte Zwischendatei-Übergabe unverändert.

### App-Links als Webseite öffnen
Wenn ein Suchergebnis einen Android-App-Link (`intent://`) mit einer gültigen HTTPS-Webalternative anbietet, kann Rocky diese nach Bestätigung im selben Tab öffnen. Externe Apps werden nicht automatisch gestartet; HTTP-Fallbacks, unbekannte Protokolle und ungültige Ziele bleiben gesperrt. Die Anzeige nennt den Zielhost. Ohne HTTPS-Alternative die normale Webseitenadresse eingeben. Gerätetest offen.

### WebView-Navigation
Bereits vom WebView ausgelöste HTTP(S)-Links verwenden eine getrennte, begrenzte Origin-Prüfung. Das normale Chromium-Parsing der Pfad-/Query-Zeichen und Weiterleitungen bleibt erhalten. Die strengere URL-Prüfung für Adresseingabe, Lesezeichen/Verlauf, Downloads, externe App-Links, Autofill und separate Netzabrufe bleibt unverändert. Kein automatischer externer App-Start, normaler TLS-/Safe-Browsing-Schutz bleibt aktiv.
