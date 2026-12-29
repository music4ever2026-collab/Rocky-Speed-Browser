# Rocky Speed Browser

**Web. Streaming. Development.**
Ein eigenständiger, schlanker Android-Browser für Smartphone und Tablet, mit der vertrauten schwarz-blauen Oberfläche von Rocky Media Center und direkt erreichbaren Entwicklungswerkzeugen.

Rocky Speed Browser ist ein separates Projekt. Rocky Media Center und Rocky Browser TV behalten ihre eigenen Apps, App-IDs, Daten und Entwicklungszweige.

## Erste Testetappe

- Native, kompakte Android-Oberfläche mit Adressleiste, expliziter Websuche, Vor-/Zurück, Neu laden/Stopp und maximal sechs lokalen WebView-Tabs.
- Lesezeichen und Verlauf lokal speichern, Einträge verwalten; keine Telemetrie, keine Synchronisierung, keine automatische Adressvorschlag-Anfrage.
- Standard-HTTPS für eingegebene Domains; bewusst eingegebene HTTP-Adressen funktionieren mit sichtbarem Hinweis. WebView-Zertifikatsfehler werden abgewiesen, gemischte Inhalte nicht global freigegeben.
- HTML5-Wiedergabe mit einem eigenen Vollbild-Container, Rückweg über Zurück, Display während der Vollbildwiedergabe aktiv. Desktop-/Mobilmodus pro Tab.
- Seitensuche, Links teilen, bewusstes Öffnen eines Links in einem neuen Tab, explizite Android-Dateiauswahl und Downloadbestätigung.
- Entwicklerknopf **`</> Dev`**, direkt im normalen Browser erreichbar:
  - **Aktuelles DOM**: Struktur der bereits gerenderten Seite als begrenzter, lesbarer HTML-Text.
  - **Server-Quelltext**: ausdrücklich neu ausgeführter GET-Abruf, ohne Weitergabe von WebView-Login-Cookies; keine Behauptung, dass dies die ursprüngliche Antwort der vorigen Navigation sei.
  - **JavaScript-Konsole**: maximal 100 gepufferte Meldungen des Tabs seit dem letzten Navigationsstart, einschließlich möglicher Frames. Nur im Arbeitsspeicher.
  - Seiteninfo, paginierte Quelltextanzeige, Textsuche und bewusstes Kopieren.
- Keine Android-Entwickleroptionen und keine USB-Debugging-Freigabe für diese lokalen Ansichten erforderlich. Remote-WebView-Debugging bleibt aus.

## Technische Grundlage

- Native Android-Views und die Chromium-basierte **Android System WebView**, nicht eine eigene Kopie von Chrome oder eine neue Browser-Engine.
- Android 8 (API 26) aufwärts, erste Testversion für Mobilgeräte. Unterstützte Webseiten, Codecs, geschützte Wiedergabe und tatsächliche Performance hängen von der installierten WebView und dem Gerät ab.
- Maximal sechs Tabs; neue leere Tabs erzeugen erst bei tatsächlicher Navigation eine WebView. Keine künstliche Hintergrund-Vorabnavigation. Begrenzte lokale Historie, Quelltext-, Konsolen- und DOM-Daten.
- Eigene Paket-ID: `de.firetvstick2k2.rockyspeedbrowser`.
- Keine Browser-Zertifikat-Umgehung, keine DRM-Umgehung, kein automatisches Ausführen fremder App-Intents.

## Entwicklungsstand

Die erste Etappe ist auf `development`. Der Android-Build #2 (0.1.2) wurde erfolgreich als Debug-Test-APK gebaut. Seit dem folgenden Signing-Paket werden erfolgreiche Development-Builds nach den Pflichtprüfungen als **signierte [Test-Releases mit direkter APK](https://github.com/music4ever2026-collab/Rocky-Speed-Browser/releases)** vorbereitet. Der erste signierte Release-Build und die App-Signaturprüfung stehen noch aus; die bisherige Debug-APK besitzt keine stabile Updateidentität. Eine bereits installierte Debug-APK mit anderer Signatur lässt sich nicht darüber aktualisieren. Main wird erst nach ausdrücklicher Freigabe und tatsächlichem Test aktualisiert.

[Roadmap und Testplan](docs/ROADMAP.md) · [Technische Übergabe](docs/HANDOFF.md)

## Danke

Entwickelt gemeinsam von Andre und Robo-Rocky. Danke an die Android- und Chromium/WebView-Entwickler sowie an die Open-Source-Projekte, auf denen die Android-Werkzeuge aufbauen. Der begrenzte DOM-Serializer entsteht aus unserem eigenen Rocky Media Center, die Browser-App bleibt eigenständig.
