# Google-Kontoverknüpfung für Freiraum 1.1.1 einrichten

Die App verwendet Googles AuthorizationClient und die offizielle YouTube Data API v3. Der Code für Anmeldung, Lesezugriff auf Abos/eigene Playlists, erneute Freigabe und Widerruf ist enthalten. Google muss aber zuerst das App-Paket und dessen Signatur deinem Cloud-Projekt zuordnen. Ohne diese Registrierung schlägt die Anmeldung fehl; normale Suche und Hintergrundwiedergabe benötigen diese Einrichtung nicht.

## Einmalige Registrierung

1. Öffne [Google Cloud Console](https://console.cloud.google.com/) und erstelle oder wähle ein Projekt.
2. Aktiviere im Projekt die **YouTube Data API v3**.
3. Richte unter **Google Auth Platform** Branding und Zielgruppe ein. Für persönliche Nutzung wähle eine externe App im Testbetrieb und füge dein Google-Konto als Testnutzer hinzu.
4. Ergänze unter Datenzugriff ausschließlich den Scope `https://www.googleapis.com/auth/youtube.readonly`.
5. Erstelle unter Clients eine **OAuth-Client-ID vom Typ Android** mit:
   - Paketname: `at.freiraum.video`
   - SHA-1-Zertifikatfingerabdruck für die hier gebaute APK: `B4:24:68:C4:87:FF:41:58:63:1C:EE:78:BF:1D:1A:F2:79:7F:CD:C6`
6. Installiere `Freiraum-1.1.1.apk`, öffne **YouTube-Konto · Abos & Playlists**, tippe **Mit Google verknüpfen** und bestätige den Lesezugriff im Google-Dialog.

Es muss kein Client-Secret in den Quellcode, in GitHub oder in die APK eingetragen werden. Die Android-Zuordnung erfolgt über Paketname und Signatur. Für diese Implementierung ist auch keine Web-Client-ID erforderlich. Die Anmeldung benötigt aktuelle Google Play-Dienste auf dem Gerät. Geräte ohne diese Dienste können weiterhin die normale Suche und Wiedergabe nutzen.

**Wichtig bei eigenen Builds:** Der oben angegebene SHA-1 gehört nur zum lokal vorhandenen Signaturschlüssel dieser ausgelieferten APK. Bei einem neuen Checkout erzeugt `build.ps1` einen neuen Schlüssel; dessen SHA-1 muss zusätzlich in einem passenden Android-OAuth-Client registriert werden. Den richtigen Wert zeigt:

```powershell
& .\.tools\jdk\bin\keytool.exe -list -v -keystore .signing/development.jks -storepass android -alias androiddebugkey
```

Der Fingerabdruck ist öffentlich; der private Schlüssel in `.signing/` darf nicht hochgeladen werden.

## Verhalten und Datenschutz

- Zugriff ausschließlich auf lesbare YouTube-Kontodaten: Abos, eigene Playlists und darin enthaltene technisch abrufbare Videos.
- Google fragt nach deiner Zustimmung. Freiraum verarbeitet kein Google-Passwort und fordert keine Schreibrechte an.
- Zugriffstokens werden ausschließlich im Arbeitsspeicher gehalten. Google Play-Dienste verwalten die Freigabe. Nach einem App-Neustart oder Ablauf kann eine erneute Zugriffsprüfung nötig sein.
- Lokal gespeichert werden nur Verknüpfungsstatus und Kanal-Anzeigename. Die Kontodatenlisten bleiben im Arbeitsspeicher.
- Kontotokens gehen ausschließlich an `www.googleapis.com/youtube/v3/` beziehungsweise beim Widerruf an `oauth2.googleapis.com/revoke`. Sie werden nicht an NewPipe Extractor oder Video-CDNs weitergegeben.
- **Kontoverknüpfung trennen** widerruft den Zugriff bei Google und entfernt die lokalen Kontoinformationen. Bei einem Netzwerkfehler wird ein Fehler angezeigt; der Widerruf wird nicht als erfolgreich ausgegeben.
- Der Login schaltet keine privaten, kostenpflichtigen oder alters-/regional gesperrten Streams im NewPipe-Player frei. Der Abruf der Kontolisten und die öffentliche Videowiedergabe sind getrennte Funktionen.
- Eine Synchronisierung des YouTube-Wiedergabeverlaufs wird nicht implementiert.

## Typische Fehler

- **Fehler 10 / DEVELOPER_ERROR:** Paketname oder Zertifikat passt nicht zum Android-OAuth-Client.
- **Zugriff blockiert / access_denied:** Testnutzer, Zielgruppe, Scope oder Google-Freigabe prüfen.
- **API nicht aktiviert / accessNotConfigured:** YouTube Data API v3 im selben Projekt aktivieren.
- **quotaExceeded:** Das API-Kontingent des Projekts wurde erreicht.
- Für eine Nutzung durch weitere Personen können Veröffentlichung, Datenschutzangaben und Googles OAuth-Verifizierung erforderlich sein.

## Prüfung auf dem Handy

1. Anmeldung bestätigen; Abos und eigene Playlists laden, eine Playlist und ein Video öffnen.
2. Video starten und den Bildschirm sperren: Ton muss weiterlaufen, Pause/Fortsetzen muss über die System-Mediensteuerung funktionieren.
3. App über die Benachrichtigung wieder öffnen: Position und Wiedergabe dürfen nicht neu starten.
4. Kopfhörer trennen: Wiedergabe muss pausieren. Einen Anruf simulieren und Audiofokus prüfen.
5. **Wiedergabe beenden** stoppt die Wiedergabe. Anschließend die Kontoverknüpfung trennen und die erneute Google-Freigabe prüfen.

Kompilierung und Unit-Tests ersetzen diese Geräte- und Kontotests nicht. Ohne eingerichtetes Cloud-Projekt kann die Google-Anmeldung nicht Ende zu Ende geprüft werden.

Quellen: [AuthorizationClient](https://developers.google.com/android/reference/com/google/android/gms/auth/api/identity/AuthorizationClient), [YouTube-Abos](https://developers.google.com/youtube/v3/guides/implementation/subscriptions), [YouTube-Playlists](https://developers.google.com/youtube/v3/guides/implementation/playlists), [Android-Hintergrundwiedergabe](https://developer.android.com/media/media3/session/background-playback).
