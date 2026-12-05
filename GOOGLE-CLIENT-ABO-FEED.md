# Google-Anmeldung für den Abo-Feed einrichten

Freiraum nutzt die **YouTube Data API v3** mit **Lesezugriff**. Damit lädt der Abo-Feed neue Videos abonnierter Kanäle. Für Videosuche und normale Wiedergabe ist keine Kontoverknüpfung nötig.

## 1. Google-Cloud-Projekt vorbereiten

1. In der [Google Cloud Console](https://console.cloud.google.com/) ein eigenes Projekt für Freiraum auswählen oder anlegen.
2. Unter **APIs und Dienste → Bibliothek** die **YouTube Data API v3** aktivieren.
3. In der **Google Auth Platform** den Zustimmungsbildschirm einrichten, z. B. mit dem App-Namen **Freiraum** und einer eigenen Kontaktadresse.
4. Unter **Zielgruppe** für einen privaten Test **Extern** und **Testing** beibehalten. Das Google-Konto, dessen YouTube-Abos angezeigt werden sollen, als **Testnutzer** hinzufügen.
5. Unter **Datenzugriff** nur den YouTube-Bereich `https://www.googleapis.com/auth/youtube.readonly` hinzufügen. Keine YouTube-Schreibberechtigung auswählen.

Wenn API, Zustimmungsbildschirm, Lesezugriff und Testnutzer für Freiraum bereits eingerichtet sind, können sie unverändert bleiben.

## 2. Android-OAuth-Client anlegen

Im selben Projekt **Google Auth Platform → Clients → Client erstellen** öffnen. Anwendungstyp **Android** wählen und den Paketnamen sowie den **SHA-1 des Signaturzertifikats** der tatsächlich installierten APK eintragen:

| APK | Paketname |
| --- | --- |
| Freiraum (normaler Build) | `at.freiraum.video` |
| Freiraum Vorschau (Gradle mit `-PfeedPreview`) | `at.freiraum.video.feedpreview` |

Den Fingerabdruck direkt an der APK prüfen (das Programm `apksigner` liegt in den Android SDK Build Tools):

```sh
apksigner verify --print-certs /pfad/zur/Freiraum.apk
```

Den Eintrag **Signer #1 certificate SHA-1 digest** verwenden, nicht die SHA-256-Prüfsumme der APK. Eigene Builds können einen anderen Signaturschlüssel haben. Für die bereits im Chat ausgelieferte **Abo-Feed-Vorschau** lautet der geprüfte SHA-1 `81:B9:15:20:64:16:E4:F2:6F:CD:42:70:8B:C4:11:09:42:7D:7F:45`. Dieser Wert gilt nicht pauschal für andere Builds.

**Normale App und Vorschau parallel:** Einen zweiten Android-OAuth-Client anlegen, den alten nicht ersetzen. Solange Paketname und Signatur unverändert bleiben, kann ein bestehender Client auch für Updates verwendet werden. Die OAuth-Client-ID muss nicht in die App eingetragen werden. Kein API-Schlüssel, Client-Secret oder JSON-Download nötig. Private Signaturschlüssel und Tokens nicht veröffentlichen.

**Hinweis beim Trennen der Verknüpfung:** Wenn die normale App und die Vorschau dasselbe Google-Cloud-Projekt verwenden, kann **Kontoverknüpfung trennen** den Zugriff für beide widerrufen. Falls die andere App danach keinen Zugriff mehr hat, verknüpfe sie erneut. [Google: Zugriff widerrufen](https://developers.google.com/identity/protocols/oauth2/web-server#tokenrevoke)

## 3. Auf dem Handy testen

In **Freiraum → YouTube-Konto → Mit Google verknüpfen** das eingetragene Testkonto wählen, den Lesezugriff bestätigen und **Neueste Videos aus deinen Abos** öffnen. Zusätzlich lässt sich die Kontoverknüpfung über **Meine Abos** prüfen. Für Änderungen in der Cloud Console ist keine Neuinstallation nötig.

- **Code 8:** Unspezifischer interner Fehler der Google Play-Dienste. Prüfen, ob Android-Client, Paketname, SHA-1 und Testkonto zur gerade geöffneten App passen. Tritt der Fehler weiterhin auf, festhalten, ob er vor oder nach der Kontoauswahl erscheint.
- **Code 10:** Android-Client und APK-Zuordnung prüfen, insbesondere die Signatur.
- **Zugriff blockiert:** Testkonto und Testmodus prüfen. Bei einem API-Fehler prüfen, ob die YouTube Data API v3 im selben Projekt aktiv ist.

Siehe auch [Google: OAuth-Client-ID für Android](https://developers.google.com/workspace/guides/create-credentials#android) und [Google: Statuscodes der Play-Dienste](https://developers.google.com/android/reference/com/google/android/gms/common/api/CommonStatusCodes).
