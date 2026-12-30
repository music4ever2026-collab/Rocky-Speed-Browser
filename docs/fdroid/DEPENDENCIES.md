# F-Droid – Vorprüfung deklarierter Laufzeitabhängigkeiten

30.12.2026: rein lesende rekursive Auswertung der veröffentlichten Maven-POMs ab `androidx.webkit:webkit:1.13.0` aus Google Maven und Maven Central (compile/runtime, keine Test-/optionalen Abhängigkeiten). Alle 16 aufgefundenen versionierten POMs mit Apache-2.0-Lizenzdeklaration, keine fehlgeschlagenen POM-Abfragen oder unaufgelösten Versionsausdrücke. Dies ist **keine vollständig aufgelöste Gradle-RuntimeClasspath-/APK-Lizenzinventur**: Gradle-Module-Metadaten, Varianten, Versionskonflikte und Ausschlüsse können die tatsächliche Abhängigkeitsliste ändern; darin vorkommende Drittanbieterhinweise prüfen und den F-Droid-Scanner unverändert laufen lassen. JUnit 4.13.2 ist ausschließlich Testabhängigkeit, EPL-1.0; bestehende Lizenzhinweise bleiben. Kein Gradle-Build ausgeführt.

- `androidx.webkit:webkit:1.13.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/webkit/webkit/1.13.0/webkit-1.13.0.pom))
- `androidx.annotation:annotation-experimental:1.4.1` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/annotation/annotation-experimental/1.4.1/annotation-experimental-1.4.1.pom))
- `org.jspecify:jspecify:1.0.0` – The Apache License, Version 2.0 ([POM](https://repo.maven.apache.org/maven2/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.pom))
- `androidx.core:core:1.1.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/core/core/1.1.0/core-1.1.0.pom))
- `androidx.annotation:annotation:1.8.1` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.8.1/annotation-1.8.1.pom))
- `org.jetbrains.kotlin:kotlin-stdlib:1.7.10` – The Apache License, Version 2.0 ([POM](https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/1.7.10/kotlin-stdlib-1.7.10.pom))
- `androidx.annotation:annotation:1.1.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.1.0/annotation-1.1.0.pom))
- `androidx.lifecycle:lifecycle-runtime:2.0.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime/2.0.0/lifecycle-runtime-2.0.0.pom))
- `androidx.versionedparcelable:versionedparcelable:1.1.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/versionedparcelable/versionedparcelable/1.1.0/versionedparcelable-1.1.0.pom))
- `androidx.collection:collection:1.0.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/collection/collection/1.0.0/collection-1.0.0.pom))
- `androidx.annotation:annotation-jvm:1.8.1` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/annotation/annotation-jvm/1.8.1/annotation-jvm-1.8.1.pom))
- `org.jetbrains.kotlin:kotlin-stdlib-common:1.7.10` – The Apache License, Version 2.0 ([POM](https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib-common/1.7.10/kotlin-stdlib-common-1.7.10.pom))
- `org.jetbrains:annotations:13.0` – The Apache Software License, Version 2.0 ([POM](https://repo.maven.apache.org/maven2/org/jetbrains/annotations/13.0/annotations-13.0.pom))
- `androidx.lifecycle:lifecycle-common:2.0.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-common/2.0.0/lifecycle-common-2.0.0.pom))
- `androidx.arch.core:core-common:2.0.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/arch/core/core-common/2.0.0/core-common-2.0.0.pom))
- `androidx.annotation:annotation:1.0.0` – The Apache Software License, Version 2.0 ([POM](https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.0.0/annotation-1.0.0.pom))

Offen: tatsächlichen `releaseRuntimeClasspath` im autorisierten Test/Rebuild erfassen, jede aufgelöste Komponente und deren Lizenz-/NOTICE-Informationen prüfen, F-Droid-Buildscanner und unabhängigen APK-Abgleich bestehen. Keine Scanner-Umgehung oder unzulässigen Binärbibliotheken.
