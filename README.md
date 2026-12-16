# Lommespilleren
Musikkspiller for Android: shuffle fra en mappe på telefonen, styres med Bluetooth-headset og låseskjerm, spiller videre med låst skjerm, bruker ikke nett.

**Versjon:** 0.4.1 · Nedlasting: https://kilemann.github.io/Lommespilleren/

Etterfølger for nettappen Lommespiller (repo Runlikehell.io). Nettappen kunne ikke bytte sang med låst skjerm fordi Chrome ikke lar en nettside starte ny lyd i bakgrunnen. En ekte app spiller i en bakgrunnstjeneste med varsel, slik Android forventer for musikk.

## Oppbygging
- `app/` – Android-appen (Kotlin, Media3/ExoPlayer)
  - `PlaybackService.kt` – avspillingen, i bakgrunnstjeneste med MediaSession (headset, låseskjerm, varsel)
  - `MainActivity.kt` – skjermen: mappevalg, spill/pause/neste/forrige, shuffle, info (i)
  - `FolderScan.kt` – leser lydfiler i valgt mappe og undermapper (Androids mappevalg)
  - `HeadsetPlayer.kt` – skiller appens knapper fra headset/låseskjerm, logger kilden og legger på stemmen
  - `Voice.kt` – stemmeklippene i `res/raw`
  - `EventLog.kt` – hendelsesloggen (fil i appens mappe, maks 300 linjer)
  - `Loudness.kt` – jevnt lydnivå (ReplayGain/R128 fra fila)
  - `Update.kt` – «Se etter ny versjon» mot GitHub
  - `Prefs.kt` – innstillinger, utvalg og sist spilte sang
  - `Tracks.kt` – ren logikk (filtyper, navn, sortering), med enhetstester
- `index.html` – nedlastingsside (GitHub Pages)
- `package.json` – versjonen (leses av appen ved bygging og av samlesida)
- `signing/lommespilleren.jks` – fast signeringsnøkkel, så nye versjoner kan installeres over de gamle. Den ligger åpent i repoet: det er greit for en privat app som bare installeres herfra, men den kan flyttes til GitHub-hemmeligheter senere (krever én avinstallering).

## Bygging
GitHub Actions (`.github/workflows/build.yml`) bygger ved hver push til `main`: sjekker versjonen, kjører enhetstestene, bygger APK og legger den i en GitHub-release (`v<versjon>`). APK-fila lagres ikke som artifact. Feiler bygget, legges loggen som kommentar på commiten.

Lokalt (krever Android SDK): `gradle testDebugUnitTest assembleRelease`

## Versjoner
- **0.4.1** – Overskriften på hendelsesloggen var tom til du trykket på boksen. Nå vises «▸ Hendelseslogg (antall)» med en gang.
- **0.4.0** – Fortsetter der du slapp (sang og tid lagres hvert 10. s og ved pause). Utvalg: «Spill aldri denne sangen», velg bort undermapper, angre under «Utelatte sanger». Jevnt lydnivå: demper sterke sanger ut fra ReplayGain/R128 i fila (bare demping, maks 15 dB), og loggen viser lydnivået for hver sang. «Se etter ny versjon» spør GitHub og laster ned ny APK (eneste gang appen bruker nett).
- **0.3.0** – Nytt utseende: kassett med spoler som går rundt mens musikken spiller, tidslinje med tid du kan spole i, runde knapper, mappe og shuffle side om side, stemme og hendelseslogg i egne felt (loggen åpnes ved trykk). Shuffle av heter nå «I rekkefølge».
- **0.2.0** – Trinn 2: stemmen fra nettappen («Pause», «Resume», «Next», «Play») når du trykker på headsettet eller låseskjermen, ikke på knappene i appen. Kan slås av og testes. Hendelseslogg (maks 300 linjer) som viser kilde for hver kommando, sangbytter (automatisk eller ikke), pause når en annen app tar lyden eller headsettet kobles fra, korte avbrudd fra varsler og filfeil. «Kopier logg» kopierer den med dato og versjon.
- **0.1.1** – Toppen av appen lå under statuslinja på Android 15 og nyere, så (i)-knappen ikke kunne trykkes. Nå får statuslinja og navigasjonslinja plass. Egne ikoner på spill/pause/neste/forrige (pause ble vist som blå emoji), og knappetekst uten store bokstaver.
- **0.1.0** – Første versjon av appen: mappevalg som huskes, shuffle, spill/pause/neste/forrige, styring fra headset og låseskjerm, avspilling i bakgrunnstjeneste. Pause når headsettet kobles fra. Fil som ikke kan spilles hoppes over.
