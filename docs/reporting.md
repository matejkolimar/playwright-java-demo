# Reporting a výstupy

## Čo vznikne po behu

| Výstup | Kde | Na čo |
|--------|-----|-------|
| Allure report | `target/allure-report/index.html` | hlavný report: kroky, parametre (číslo objednávky), prílohy, trendy |
| Allure výsledky | `target/allure-results/` | surové dáta, z nich sa report generuje |
| Surefire XML/TXT | `target/surefire-reports/` | JUnit XML pre CI (Jenkins, GitLab, GitHub) |
| Artefakty pri páde | `target/test-results/<Trieda>_<metóda>/` | `actorN-failure.png`, `actorN-trace.zip`, `actorN-video.webm`, pri desktop testoch aj `desktop-failure.png` |
| Screenshoty desktop appky | `target/test-results/desktop/<Trieda>_<metóda>/` | okno po každom dôležitom kroku (načítaná objednávka, údaje riadku, uložené, schválené, požiadavka dokončená), aj pri úspechu |

Pri páde sa screenshot, trace aj video priložia aj priamo do Allure k danému testu. `actor1` je hlavná stránka testu, `actor2` druhý kontext (napr. admin v back-office).

Desktop screenshoty sú v Allure priamo pri krokoch DSK testov, takže je vidieť, čo bolo v okne pred uložením a akú hlášku ukázal stavový riadok. Okno sa kreslí do obrázka z Javy, nie fotením obrazovky, takže to funguje aj na Xvfb v CI.

Na ukážku, čo report zachytí pri páde, slúži DSK-04. Padá zámerne a bežne je vylúčený (`./mvnw test -Dgroups=zamerne-padajuci -DexcludedGroups=none -Dretries=0`). V reporte potom ostane screenshot prehliadača, trace, video aj screenshot desktop okna.

Allure je zadarmo (Apache 2.0), beží headless a výsledný report je jeden HTML súbor, ktorý sa otvorí aj bez servera.

## Ako vyrobiť report

```bash
./mvnw test
scripts/report.sh          # target/allure-report/index.html
scripts/report.sh serve    # alebo lokálny server a otvorí sa prehliadač
```

Skript si pri prvom spustení stiahne Allure CLI z Maven Central do `.tools/`.

## Trace viewer

Trace je najlepší nástroj na rozbor pádu. Má každý krok, DOM snapshot pred a po akcii, sieť, konzolu a zdrojový kód.

```bash
./mvnw -q exec:java -Dexec.args="show-trace target/test-results/<test>/actor1-trace.zip"
```

Alebo bez inštalácie: pretiahnuť zip na https://trace.playwright.dev (beží lokálne v prehliadači, nič sa neodosiela).

Režim nastavíš v `config.properties`: `artifacts.trace` a `artifacts.video` = `on-failure` (default), `always` alebo `never`.

## Retry

Verejný OFBiz demo server je pomalý a zdieľaný. Surefire preto pustí padnutý test ešte raz (`-Dretries=1`, default v `pom.xml`). Test, ktorý prejde na druhý pokus, Surefire aj Allure označia ako flaky. Taký test si treba pozrieť v trace a zistiť, čo ho rozhodilo.

Pri ladení retry vypni: `./mvnw test -Dretries=0`.

## Timeouty

V `config.properties`:

- `timeout.action.ms=30000` klik, fill a pod.
- `timeout.navigation.ms=60000` načítanie stránky (OFBiz demo občas trvá desiatky sekúnd)
- `timeout.assertion.ms=20000` ako dlho web-first asercia čaká, kým platí

Na lokálnom alebo firemnom prostredí sa dajú výrazne znížiť.

## Paralelizácia

Zapína sa v `src/test/resources/junit-platform.properties` alebo z príkazového riadku:

```bash
./mvnw test -Djunit.jupiter.execution.parallel.enabled=true
```

Triedy bežia paralelne, metódy v jednej triede za sebou. Každá trieda má vlastný Playwright a Browser (PER_CLASS), takže je to bezpečné. Defaultne je to vypnuté, lebo na verejnom deme paralelné objednávky na jednom účte server zahltia. Na lokálnom OFBiz alebo vlastnom prostredí to beh citeľne zrýchli. Počet vlákien je polovica jadier (`dynamic.factor=0.5`).

Desktop testy sú výnimka. AssertJ Swing ovláda jednu myš a klávesnicu na jednom displeji, preto dva desktop testy naraz nejdú. Pri paralelnom behu ich treba pustiť zvlášť (`-Dgroups=desktop` bez paralelizácie) alebo každému vláknu dať vlastný `xvfb-run`.

## Ako to beží v CI

Workflow je v `.github/workflows/ui-tests.yml` a beží na GitHub Actions (zadarmo pre verejný repozitár). Spúšťa sa pri každom pushi na `main`, pri pull requeste, ručne (voliteľne s tagmi, napr. `smoke`) a v pracovné dni ráno.

Na runneri sa postaví všetko, čo testy potrebujú: Java 21 pre testy a Java 17 pre OFBiz, PetClinic, lokálny OFBiz s demo dátami a Chromium. Desktop testy idú pod `xvfb-run`, takže Swing appka má virtuálny displej. Prvý beh trvá okolo 12 minút, lebo sa sťahuje a buildí OFBiz. Potom sa inštalácia aj snapshot databázy vezmú z cache, takže ďalšie behy sú kratšie.

Po testoch sa vždy vyrobí Allure report:

- Na `main` (push, ručný beh, nočný beh) sa publikuje na GitHub Pages: https://matejkolimar.github.io/playwright-java-demo/. História a trendy sa preberajú z predošlého reportu.
- Pri pull requeste sa report nezverejňuje, nájdeš ho v artifacte `allure-report` pri behu.
- Keď niečo padne, v artifacte `test-results` sú screenshoty, Playwright trace, videá a logy OFBiz a PetClinic.

Zámerne padajúci test (DSK-04, trieda `ZamernePadajuciDemoTest`) sa v hlavnom workflowe nespúšťa, je vylúčený tagom `zamerne-padajuci`. Badge preto ostáva zelený.

### Ukážka pádu v CI

Na predvedenie, čo report ukáže pri páde, je samostatný workflow „Demo – zámerne padajúci test“ (`.github/workflows/demo-zlyhanie.yml`). Spúšťa sa len ručne: na GitHube Actions, vľavo vybrať workflow, Run workflow. Alebo z konzoly:

```bash
gh workflow run demo-zlyhanie.yml
```

Pustí dva testy, ktoré prejdú, a jeden, ktorý padne zámerne. Beh je preto červený, to je v poriadku. Report je potom tu: https://matejkolimar.github.io/playwright-java-demo/demo-zlyhanie/. Pri padnutom teste je hláška, že ide o zámerný pád, screenshot prehliadača aj desktop appky, Playwright trace a video. Hlavný report na koreni stránky sa tým neprepíše, oba workflowy pri nasadení poskladajú stránku z oboch reportov (`scripts/ci-pages-site.sh`).
