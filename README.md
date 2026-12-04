# playwright-java-demo

[![UI tests](https://github.com/matejkolimar/playwright-java-demo/actions/workflows/ui-tests.yml/badge.svg)](https://github.com/matejkolimar/playwright-java-demo/actions/workflows/ui-tests.yml)
[Allure report z posledného behu na main](https://matejkolimar.github.io/playwright-java-demo/) · [ukážka zámerne padajúceho testu](https://matejkolimar.github.io/playwright-java-demo/demo-zlyhanie/)

Ukážka automatizovaných UI testov v Playwright for Java na open-source Java aplikáciách, ktoré si spustíš u seba. Slúži ako vzor pre projekt, kde budeme testovať Oracle EBS (HTML časti), vlastné Java/Spring moduly a Oracle APEX len cez UI.

Testujeme tri veci:

- Apache OFBiz (open-source Java ERP), vlastná lokálna inštancia s demo dátami. Nikto iný nám ju nemení.
  - e-shop: https://localhost:8443/ecommerce/control/main
  - back-office: https://localhost:8443/ordermgr/control/main (admin / ofbiz)
  - verejné demo https://demo-stable.ofbiz.apache.org ostáva ako voliteľná možnosť
- Spring PetClinic, spustený lokálne (Spring Boot, ako naše interné moduly)
- desktop aplikáciu v Swingu, ktorá sa tvári ako Oracle Forms („medzikus“): menu, Navigátor, formuláre s mriežkou, LOV, FRM hlášky. Číta a zapisuje do tej istej databázy ako lokálny OFBiz.
- dva malé webové moduly (JDK HttpServer), ktoré hrajú naše Java/Spring moduly: certifikácia a plánovanie dodávok. Bežia nad tou istou databázou.

Hlavné scenáre idú cez viac aplikácií. Zákazník objedná v e-shope, admin v back-office overí tú istú objednávku (OFB-01). DSK-01 je dlhší tok podľa reálneho projektu: e-shop → desktop (objednávka, LOV, riadky) → web modul (certifikácia) → desktop (schváliť, požiadavky) → web modul (plánovanie, sloty) → desktop → back-office. Číslo objednávky a dodávky si testy posúvajú cez `ScenarioContext`.

## Stack

Java 21, Maven, Playwright 1.65, JUnit 5, AssertJ, AssertJ Swing (desktop), Allure 2. Lokálny OFBiz 24.09 potrebuje Java 17. Všetko zadarmo a open source.

## Rýchly štart

```bash
# 1. prehliadač pre Playwright (raz)
./mvnw -q test-compile exec:java -Dexec.args="install chromium"

# 2. lokálny OFBiz (prvýkrát ho stiahne a nahrá demo dáta, potom štartuje za ~30 s)
export OFBIZ_JAVA_HOME=/cesta/k/jdk-17
scripts/start-ofbiz.sh

# 3. PetClinic lokálne (bez neho sa PetClinic testy preskočia)
scripts/start-petclinic.sh

# 4. testy
./mvnw test                         # máš displej (Windows, Linux s GUI)
xvfb-run -a ./mvnw test             # Linux bez displeja, napr. server alebo CI

# 5. report
scripts/report.sh        # otvor target/allure-report/index.html
```

Užitočné prepínače:

```bash
./mvnw test -Dgroups=smoke                 # len smoke
./mvnw test -Dgroups=desktop               # len desktop scenáre
./mvnw test -Dtest=OrderCrossAppTest       # jeden test
./mvnw test -Dgroups=zamerne-padajuci -DexcludedGroups=none -Dretries=0   # DSK-04, padá zámerne (ukážka reportu)
./mvnw test -Dheadless=false -Dslowmo.ms=300   # vidieť, čo robí
./mvnw test -Dretries=0                    # bez opakovania pri ladení
./mvnw test -Dofbiz.env=public             # proti verejnému demu (desktop testy sa preskočia)
```

Konfigurácia je v `src/test/resources/config.properties`. Každá hodnota sa dá prepísať cez `-D` alebo env premennú (`OFBIZ_ENV`, `OFBIZ_BASE_URL`, `OFBIZ_ADMIN_PASSWORD`, ...).

## Lokálny OFBiz

Skripty v `scripts/`:

| Skript | Čo robí |
|--------|---------|
| `install-ofbiz.sh` | stiahne OFBiz 24.09.09, pridá Derby network server, nahrá demo dáta a uloží snapshot databázy |
| `start-ofbiz.sh` | spustí OFBiz na pozadí a počká, kým odpovedá (ak nie je nainštalovaný, najprv ho nainštaluje) |
| `stop-ofbiz.sh` | zastaví OFBiz |
| `reset-ofbiz.sh` | zastaví OFBiz, vráti databázu na čisté demo dáta zo snapshotu (pár sekúnd) a znova spustí |

OFBiz sa inštaluje do `.ofbiz/` v repozitári (je v `.gitignore`). Iné miesto sa dá nastaviť cez `OFBIZ_HOME`. Log je v `.ofbiz/ofbiz.log`.

Pred dôležitým behom alebo keď sa dáta rozbijú, stačí `scripts/reset-ofbiz.sh`. Testy si zakladajú vlastné objednávky a zákazníkov, takže opakované behy bez resetu tiež fungujú.

Prečo Derby port 1527: OFBiz má zabudovanú databázu Derby. Skript zapne jej sieťový server (len na localhost), aby sa k tej istej databáze dostala desktop aplikácia cez JDBC. Presne tak ako Forms zapisujú priamo do EBS databázy.

### Na vlastnom PC

Čo treba:

- Java 17 pre OFBiz (napr. Temurin 17). Novšia Java s OFBiz 24.09 nejde.
- Java 21 pre testy. Stačí aj jedna Java 21 v `JAVA_HOME` a cestu k 17 dať do `OFBIZ_JAVA_HOME`.
- RAM: OFBiz si zoberie okolo 1 GB, prehliadač a Maven ďalší 1 až 2 GB. S 8 GB je to v pohode.
- Disk: okolo 1,5 GB (OFBiz, Gradle cache, demo databáza).
- Čas: prvá inštalácia 5 až 10 minút podľa internetu (sťahovanie, build, demo dáta). Na testovacom stroji trvalo nahranie dát necelé 3 minúty. Každý ďalší štart okolo 30 sekúnd, reset tiež.

Linux a macOS: skripty vyššie fungujú tak, ako sú. Potrebujú `bash`, `curl` a `unzip`.

Windows: najjednoduchšie je WSL2 (Ubuntu), tam fungujú skripty bez zmeny. Bez WSL ručne v PowerShelli:

1. Stiahni https://downloads.apache.org/ofbiz/apache-ofbiz-24.09.09.zip a rozbaľ ho do `.ofbiz\` v repozitári.
2. V `dependencies.gradle` pod riadok s `org.apache.derby:derbytools` pridaj `runtimeOnly 'org.apache.derby:derbynet:10.16.1.1'`.
3. `set JAVA_HOME=C:\cesta\k\jdk-17` a v priečinku OFBiz spusti `init-gradle-wrapper.bat`, potom `gradlew.bat cleanAll loadAll`.
4. Vytvor `runtime\data\derby\derby.properties` s riadkami `derby.drda.startNetworkServer=true`, `derby.drda.host=localhost` a `derby.drda.portNumber=1527`.
5. `gradlew.bat ofbiz` spustí OFBiz, zastaví sa cez Ctrl+C. Na reset si skopíruj priečinok `runtime\data\derby` hneď po kroku 4 a neskôr ho len vráť späť.

Testy potom bežia normálne cez `mvnw.cmd test`. Desktop app sa na Windows otvorí na obrazovke, počas testu na ňu neklikaj.

## Desktop app (Forms stand-in) a web moduly

Swing aplikácia, ktorá vzhľadom a správaním pripomína Oracle Forms: menu, toolbar, Navigátor podľa oprávnenia, formulár „Objednávky odberateľov“ (hlavička, mriežka riadkov, záložky, LOV, dialóg „Údaje riadku“, Schváliť), formulár „Požiadavky“ (odoslanie programu, fázy Čakajúce, Beží, Dokončené) a stavový riadok s FRM hláškami. Dáta a názvy sú vymyslené. Testy ju spúšťajú samé. Ručne si ju pustíš takto (OFBiz musí bežať):

```bash
./mvnw -q compile exec:java -Dexec.mainClass=sk.demo.forms.FormsMain
./mvnw -q compile exec:java -Dexec.mainClass=sk.demo.modules.ModulesApp   # moduly na http://localhost:8090/cert/doklady a /plan/dodavky
```

Čo to ukazuje a čo nie, je popísané v [architektúre](docs/architektura.md#oracle-forms-a-desktop-stand-in). Skrátka: tok web → desktop → web modul → desktop a driver vrstvu áno, kompatibilitu s reálnymi Oracle Forms nie.

### Ako testujeme desktop appku

Cez AssertJ Swing (zadarmo, open source, Apache 2.0). Beží v tej istej JVM ako appka a komponenty nájde podľa mena (`setName`, ako `data-testid` na webe). Podpora je len komunitná, posledné vydanie 3.17.1 je zo septembra 2020, repozitár nie je archivovaný. Funguje to len pre našu Swing appku, nie pre reálne Oracle Forms. Pre Forms prichádza do úvahy Java Access Bridge (zadarmo, v JDK, len Windows), SikuliX/OculiX (zadarmo, podľa obrazu) alebo TestComplete (platený, podpora SmartBear). Zmenila by sa len trieda `FormsDriver`. Viac je v [architektúre](docs/architektura.md#ako-testujeme-desktop-appku).

## Video z behu testov

Ak nechceš ukazovať test naživo (alebo sa niečo pokazí), dá sa nahrať na virtuálnom displeji, bez reálnej obrazovky:

```bash
scripts/record-demo.sh hero              # DSK-01, ~3 min, výstup videos/demo-hero.mp4
scripts/record-demo.sh failure           # DSK-04, test, ktorý padá zámerne
scripts/record-demo.sh report ok         # prechádzka po Allure reporte (po predošlom behu)
```

Skript spustí Xvfb a xfwm4, poskladá okná na jednu obrazovku 1920x1080 (prehliadač vľavo, Forms vpravo hore, zoznam krokov dole), nahráva cez ffmpeg a testy pustí s `-Ddemo.mode=true -Dheadless=false -Dslowmo.ms=400`. V demo režime sa zobrazuje kurzor, kliky sa zvýrazňujú a po každom kroku je krátka pauza. Treba `Xvfb`, `xfwm4`, `wmctrl` a `ffmpeg`. Rovnaké prepínače fungujú aj ručne na tvojom PC: `./mvnw test -Dtest=OrderToDeliveryCrossAppTest -Ddemo.mode=true -Dheadless=false -Dslowmo.ms=400`.

## Štruktúra

```
src/test/java/sk/demo/ui/
  scenarios/   testy, jeden scenár = jeden test (OFB-xx, DSK-xx, PC-xx)
  steps/       biznisové kroky, Allure steps
  pages/       page objects a komponenty, jediné miesto s lokátormi
  desktop/     FormsDriver (AssertJ Swing), jediné miesto s názvami komponentov desktop appky
  demo/        pomôcky na nahrávanie (panel s krokmi, prechádzka po reporte)
  core/        BaseTest (fixtures), ScenarioContext, artefakty pri páde
  config/      Config
  data/        test data builders
src/main/java/sk/demo/
  forms/       desktop app (Forms stand-in), Swing
  modules/     web moduly certifikácie a plánovania (JDK HttpServer)
  shared/      prístup do databázy (JDBC) a logika nad tabuľkami OFBiz a XXD_*
docs/          scenáre, architektúra, lokátory, reporting, best practices
scripts/       OFBiz install/start/stop/reset, PetClinic start/stop, Allure report
.github/       GitHub Actions workflow (ui-tests.yml)
```

## Dokumentácia

- [Testovacie scenáre](docs/scenare.md): 10 scenárov, 9 automatizovaných
- [Architektúra a patterny](docs/architektura.md): prečo POM + kroky + ScenarioContext, Oracle Forms a desktop stand-in
- [Lokátory](docs/lokatory.md): ako vyberáme elementy, OFBiz quirks, kedy chcieť `data-testid` od vývojárov (so šablónou požiadavky)
- [Reporting](docs/reporting.md): Allure, trace, video, retry, timeouty, paralelizácia
- [Best practices](docs/best-practices.md): čakanie, izolácia, storageState, tagy, codegen, CI

## Na čo si dať pozor

- Verejné OFBiz demo (`-Dofbiz.env=public`) je zdieľané. Je pomalé (OFB-01 trvá okolo 50 s) a dáta na ňom menia aj iní. Preto dlhšie timeouty, jeden retry a unikátne testovacie dáta. Lokálne je OFB-01 zhruba dvakrát rýchlejší.
- Ak niekto viackrát zle zadá heslo k `DemoCustomer`, OFBiz účet na 5 minút zablokuje. Test to rozpozná a skončí so zrozumiteľnou hláškou. Stačí počkať a pustiť znova (lokálne aj `scripts/reset-ofbiz.sh`).
- Lokálny OFBiz má iný vzhľad back-office ako verejné demo: Logout nie je viditeľný odkaz, ale schovaný v menu pod avatarom. Preto test kontroluje, že odkaz na logout existuje, nie že je viditeľný.
- Desktop testy potrebujú displej a lokálny OFBiz. Ak niečo chýba, preskočia sa s vysvetlením, nespadnú.
- Desktop app nie sú Oracle Forms. Je to náhrada na ukážku toku, viď architektúra.

## Licencia

MIT, viď [LICENSE](LICENSE). OFBiz a PetClinic sú Apache 2.0 a nie sú súčasťou repozitára.
