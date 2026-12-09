# Lommespilleren (repo Lommespilleren)
Musikkspiller for Android (Kotlin, Media3). Etterfølger for nettappen Lommespiller (repo Runlikehell.io, beholdes som backup).
Nedlastingsside: https://kilemann.github.io/Lommespilleren/

## Regler for alt arbeid i dette repoet
- Svar brukeren på norsk. Commit-meldinger på norsk, med versjon først (f.eks. «Lommespilleren 0.2.0: kort beskrivelse»).
- Hver endring får nytt versjonsnummer (MAJOR.MINOR.PATCH) og en linje i endringsloggen. Versjonen skal være lik på alle stedene under.
- Lever rett på `main` når resultatet er godt nok. Kjør `git fetch origin main` og rebase før push.
- Testdrevet utvikling (TDD) bare når brukeren ber om det. Eksisterende tester kjøres alltid (skjer i GitHub Actions).
- Tekniske påstander skal sjekkes mot dokumentasjon eller kilde, ikke gjettes.
- Appen står på samlesida (kilemann.github.io). Den skal vise navn, versjon og en (i)-knapp øverst til venstre. (i) åpner info med bruksanvisning og versjonsliste.
- GitHub Actions skal ikke lagre APK som artifact, bare i releasen.

## Versjon står her
- `package.json` (styrer versionName/versionCode i appen)
- `README.md`: `**Versjon:**` og «Versjoner»
- `index.html`: kommentaren og «Lommespilleren vX.Y.Z»
- `app/src/main/res/values/strings.xml`: versjonslista i `info_text`
`scripts/check-version.sh` sjekker dette i bygget.

## Bygging og testing
Android SDK kan ikke lastes ned i Claude-økter: bygg og enhetstester kjøres av GitHub Actions ved push. Resultatet: ny release `v<versjon>` (sjekk med `gh api repos/kilemann/Lommespilleren/releases`), eller ved feil en kommentar på commiten med loggen (`gh api repos/kilemann/Lommespilleren/commits/<sha>/comments`). Actions-API-et er ikke tilgjengelig fra økten.
Kan ikke testes automatisk: avspilling, headset, låseskjerm og installasjon på telefon.
