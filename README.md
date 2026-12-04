# Freiraum für Android

Eine eigenständige Android-App mit deutscher Videosuche und direkter Wiedergabe über NewPipe Extractor. Keine Anmeldung, keine eigenen Werbeeinblendungen, keine Analyse-SDKs und kein zwischengeschalteter Video-Server.

Repository: [forsti94/Freiraum](https://github.com/forsti94/Freiraum). Die APK und das Quellcode-Auslieferungsarchiv werden beim lokalen Bau im Ordner `output/` erzeugt; generierte Dateien und private Signaturschlüssel werden nicht im Repository gespeichert.

## Installieren

1. `output/Freiraum-1.0.apk` auf dein Android-Handy übertragen.
2. Die Datei dort öffnen und dem verwendeten Browser oder Dateimanager bei Bedarf „Unbekannte Apps installieren“ erlauben.
3. „Installieren“ wählen und Freiraum starten.

Benötigt Android 8.0 oder neuer und eine Internetverbindung. Die APK ist mit einem lokalen Entwicklungsschlüssel signiert. Es ist kein Play-Store-Paket. Den privaten Schlüssel aus `.signing/` aufbewahren, falls spätere Versionen als Update derselben Installation gebaut werden sollen; er wird nicht im Quellcode-Archiv verteilt.

## Funktionen

- YouTube-Videos suchen, Vorschaubilder und Kanalnamen anzeigen.
- Weitere Suchergebnisse laden.
- Videos mit Ton im integrierten Media3-Player ansehen.
- Qualität wählen, im Video springen und Vollbild einschalten.
- YouTube-, Shorts- und Live-Links einfügen oder über „Teilen“ an Freiraum senden.
- Wiedergabe pausiert beim Verlassen der App; Position bleibt bei Rückkehr erhalten.

## Grenzen und Datenschutz

„Beliebige Videos“ bedeutet hier öffentlich zugängliche, technisch abrufbare Videos. Private, kostenpflichtige, regional gesperrte oder altersbeschränkte Inhalte können nicht zugesichert werden. Ein Google-Login ist nicht implementiert. YouTube kann Zugriffe blockieren oder seine Schnittstellen ändern. Dann kann ein Update der Extractor-Bibliothek nötig werden. Eine dauerhaft funktionierende werbefreie Wiedergabe wird nicht garantiert. Sponsoring, das Bestandteil eines Videos ist, bleibt erhalten.

Suchanfragen, Videoabrufe und Vorschaubilder gehen direkt an YouTube/Google. Dabei wird unter anderem die IP-Adresse übertragen. Die App speichert keinen dauerhaften Suchverlauf. Sie erfordert nur Internet- und Netzwerkstatus-Berechtigung. Sie enthält keine Download-Funktion und keinen Hintergrunddienst.

## Selbst bauen (Windows)

```powershell
.\bootstrap.ps1
.\build.ps1
```

`bootstrap.ps1` lädt Temurin JDK 17, Gradle 8.13 und das Android-SDK ausschließlich in `.tools/` und akzeptiert die zum Bau benötigten Android-SDK-Lizenzen. `build.ps1` erzeugt einen lokalen Entwicklungsschlüssel, baut die APK, führt Unit-Tests und Android Lint aus und prüft die APK-Signatur. Für einen zusätzlichen echten Netzwerk-Test von Suche, Folgeseite, Stream-Extraktion und Medienabruf:

```powershell
.\build.ps1 -Verify
```

Die App lässt sich alternativ als Gradle-Projekt in Android Studio öffnen. Nach `bootstrap.ps1` und `build.ps1` sind die lokale SDK-Konfiguration und Signaturdatei angelegt. Der Live-Test kann an YouTube-Sicherheitsprüfungen oder Netzwerksperren scheitern und ersetzt keinen Test auf einem Android-Gerät.

## Prüfstand der ersten Version

APK-Bau, vier Unit-Tests, Android Lint (keine Fehler), APK-Signatur sowie der Live-Abruf von Suche, Folgeseite, Stream-Informationen und einem tatsächlichen HLS-Videosegment wurden erfolgreich geprüft. Die Oberfläche und Wiedergabe auf einem echten Android-Gerät wurden noch nicht getestet. Live-Tests sind Momentaufnahmen und können später durch Änderungen oder Sperren bei YouTube anders ausfallen.

## Lizenz und Abhängigkeiten

Freiraum steht unter GPL-3.0-or-later; siehe `LICENSE`. Keine offizielle App von Google, YouTube oder Team NewPipe.

- [NewPipe Extractor v0.27.1](https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1), GPL-3.0-or-later.
- [AndroidX Media3 1.5.1](https://github.com/androidx/media/tree/1.5.1), Apache-2.0.
- [AndroidX RecyclerView](https://developer.android.com/jetpack/androidx/releases/recyclerview), Apache-2.0.
- [OkHttp 4.12.0](https://github.com/square/okhttp/tree/parent-4.12.0), Apache-2.0.
- Weitere transitiv verwendete Bibliotheken werden von Gradle aufgelöst. Ihre Versionsangaben und Quellarchive liegen im Auslieferungsarchiv unter `dependency-sources/`.

Der zugehörige App-Quellcode mit Bauanleitung und Abhängigkeitsquellen wird als `output/Freiraum-1.0-Quellcode.zip` mitgeliefert. Die komplette unveränderte NewPipe-Extractor-Quelle liegt zusätzlich unter `upstream-sources/` im Quellcode-Archiv.
