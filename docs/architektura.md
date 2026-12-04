# Architektúra a patterny

## Vrstvy

```
scenarios/   testy (JUnit 5). Čítajú sa ako scenár: kto, čo robí a čo má platiť.
   │
steps/       biznisové kroky („prihlás zákazníka“, „sprav checkout“, „over objednávku v back-office“).
   │         Každý krok je Allure step, takže je vidno v reporte.
   │
pages/       page objects a component objects. Jediné miesto, kde sú lokátory.
   │
core/        BaseTest (fixtures), ScenarioContext, artefakty pri páde.
config/      Config (properties + env premenné).
data/        test data builders (CustomerData, OwnerData) a unikátne hodnoty.
```

Pravidlá:

- Test nevolá Playwright priamo, len kroky. Výnimka sú krátke negatívne testy, kde by krok nič nepridal (PC-02, PC-03).
- Kroky nepoznajú selektory, volajú page objects.
- Page object nerobí biznisové rozhodnutia, len vie, ako obrazovku ovládať a čo na nej nájsť.
- Asercie sú v krokoch (alebo v teste). Page object vracia `Locator`, krok nad ním spraví `assertThat(...)`.

## ScenarioContext

Jednoduchá mapa na jeden test. Keď krok v e-shope vytvorí objednávku, uloží `ORDER_ID`. Krok v back-office si ho vyberie. Ak hodnota chýba, hodí jasnú chybu („did the previous step run?“).

Pri EBS + Java moduloch to bude rovnaké: číslo dokladu z EBS si uložíme a overíme ho v TSM alebo v APEX.

## Fixtures (BaseTest)

- Jeden `Playwright` a `Browser` na testovú triedu. Playwright objekty nie sú thread-safe, takže pri paralelnom behu má každá trieda svoje.
- Nový `BrowserContext` a `Page` pre každý test. Žiadne zdieľané cookies ani session medzi testami.
- `newActor(storageState)` otvorí ďalší izolovaný kontext pre druhého používateľa alebo druhú aplikáciu v tom istom teste (zákazník v e-shope a admin v back-office).
- Každý kontext nahráva trace a video. `FailureWatcher` (JUnit extension) po teste povie, či padol. Pri páde sa uloží screenshot, trace a video a priložia sa do Allure. Pri úspechu sa zahodia.

## Ktoré patterny sa pri UI automatizácii používajú

Page Object Model (POM). Každá obrazovka je trieda s lokátormi a akciami. Najrozšírenejší pattern, odporúča ho aj dokumentácia Playwrightu. Jednoduchý na pochopenie, ľahko sa doň zapojí nový človek. Pri veľkých projektoch sa page objects nafúknu, ak sa do nich pchá aj biznis logika.

Component objects (fluent page objects). Opakujúce sa časti (cookie lišta, grid, lookup, menu) sú samostatné triedy, ktoré sa skladajú do stránok. Metódy vracajú `this` alebo ďalšiu stránku, takže sa dajú reťaziť. Tu je to `CookieConsent`. V EBS a APEX bude takých komponentov veľa: LOV lookup, interaktívny grid, date picker.

Screenplay. Actor má schopnosti (BrowseTheWeb), robí tasks a pýta sa questions. Dobre sa škáluje na veľké tímy a veľa aktérov. Pre malý tím je to veľa tried a abstrakcie navyše, krivka učenia je strmšia. V Jave ho poznáš zo Serenity BDD.

Test data builders. Dáta sa skladajú v kóde s rozumnými defaultmi a test prepíše len to, čo ho zaujíma (`OwnerData.random().withLastName("")`). Ide s akýmkoľvek z patternov vyššie.

BDD / Gherkin (Cucumber). Scenáre píše biznis v slovenčine/angličtine a kód ich mapuje na kroky. Zmysel má, keď scenáre reálne číta a píše niekto mimo testerov. Inak je to vrstva navyše na údržbu.

## Prečo tento mix

POM s krokovou vrstvou navrchu (niekto tomu hovorí „POM + business layer“ alebo „steps pattern“):

- POM je štandard, Claude Code aj ktokoľvek z tímu ho pozná a vie v ňom pokračovať.
- Kroková vrstva dáva čitateľné scenáre a pekné kroky v reporte bez Cucumbru.
- Pri cross-app tokoch (EBS → Java modul → APEX) sa kroky z rôznych aplikácií dajú skladať v jednom teste a dáta medzi nimi nesie ScenarioContext.
- Keby sme raz chceli Gherkin, kroky sa dajú priamo zavolať z Cucumber step definitions. Nič sa nezahadzuje.

Screenplay by som zvážil, až keď bude aktérov a aplikácií naozaj veľa a tím bude väčší.

## Konfigurácia

`src/test/resources/config.properties` má defaulty. Každý kľúč sa dá prepísať:

1. `-Dkluc=hodnota` pri spustení Mavenu
2. env premennou (bodky na podčiarkovníky, veľké písmená): `OFBIZ_ADMIN_PASSWORD=...`
3. súborom `config.local.properties` (je v `.gitignore`)

Ktorý OFBiz sa testuje, určuje `ofbiz.env`: `local` (default, https://localhost:8443) alebo `public` (demo-stable.ofbiz.apache.org). Ak je nastavené `ofbiz.base.url`, má prednosť pred oboma. Lokálny OFBiz má self-signed certifikát, preto `ignore.https.errors=true`. Na reálnych prostrediach s platným certifikátom to vypni.

Heslá do reálnych prostredí patria do env premenných alebo GitHub Secrets, nikdy nie do gitu. OFBiz účty v properties sú verejné demo účty z ofbiz.apache.org.

## Oracle Forms a desktop stand-in

Na projekte je medzi webovými časťami EBS aj Oracle Forms, teda „medzikus“, ktorý nie je HTML. Playwright ho nevidí. Aby demo ukázalo celý tok, je v repozitári Java Swing aplikácia `sk.demo.forms.FormsMain`, ktorá sa pozerá a správa podobne ako Forms obrazovky z projektu. Dáta aj názvy sú vymyslené, nič nie je skopírované zo zákazníckych obrazoviek.

Čo v nej je:

- hlavné okno s menu (Súbor, Upraviť, Dopyt, Akcie, Okno, Pomoc), toolbar, plocha s vnútornými oknami a stavový riadok s FRM hláškami a „Záznam: 1/1“
- Navigátor so zoznamom funkcií podľa oprávnenia. „Zmeniť oprávnenie“ (LOV) prepne medzi „Predaj – Superpoužívateľ“ a „Logistika – Plánovanie“ a zoznam funkcií sa zmení
- formulár „Objednávky odberateľov“: hlavička (polia žlté, sivé a biele podľa režimu), mriežka riadkov s editovateľným stĺpcom, záložky, LOV na sklad, dialóg „Údaje riadku“ (flexfield) s ďalšími LOV, tlačidlo Schváliť
- formulár „Požiadavky“: odoslanie programu s parametrami, tabuľka požiadaviek, ktorá sa obnovuje ručne, a fáza Čakajúce → Beží → Dokončené, ktorú robí vlákno na pozadí
- F11 zadať dopyt, Ctrl+F11 vykonať dopyt, Ctrl+S uložiť, FRM hlášky ako `FRM-40350`, `FRM-40400`, `FRM-40735`
- zapisuje priamo do databázy OFBiz (Derby cez JDBC), tak ako Forms zapisujú priamo do EBS databázy. Vlastné tabuľky majú prefix `XXD_` (v EBS by to bolo `XXENG_` a podobne)

Druhá polovica toku sú web moduly `sk.demo.modules` (JDK `HttpServer`, port 8090): modul certifikácie (doklady, záznamy o certifikácii) a modul plánovania (zoznam plánovaných dodávok, harmonogram so slotmi, detail). Majú tmavomodrú hlavičku, záložky a hlášky v štýle našich Java modulov. Pracujú nad tou istou databázou ako desktop app a OFBiz.

Testy desktop app ovládajú cez AssertJ Swing. Jediná trieda, ktorá pozná názvy komponentov, je `FormsDriver`, teda rovnaká úloha ako page object na webe. Nad ním sú `DesktopSteps` a scenár, ktorý skladá web aj desktop kroky v jednom teste (DSK-01). Web moduly majú vlastné page objecty v `pages/modules/` a `ModuleSteps`.

Ako sa tok z projektu premieta do dema:

| Reálny tok (poradie obrazoviek) | Demo |
|---------------------------------|------|
| web: vznikne objednávka | e-shop OFBiz |
| Forms: dopyt na doklad, LOV, riadky, „Údaje riadku“, uložiť | formulár Objednávky |
| web modul: záznam o certifikácii | modul certifikácie |
| Forms: schváliť (pravidlo, ktoré závisí od webu) | tlačidlo Schváliť, `FRM-40735` |
| Forms: zmena oprávnenia, súbežné požiadavky | Navigátor, formulár Požiadavky |
| web modul: zoznam plánovaných dodávok, harmonogram so slotmi | modul plánovania |
| Forms: doklad ukazuje výsledok | záložka Referenčné doklady |
| web: kontrola v základnej aplikácii | OFBiz back-office |

### Ako testujeme desktop appku

Desktop appku ovládame cez [AssertJ Swing](https://github.com/assertj/assertj-swing). Je zadarmo, open source (Apache 2.0) a beží v tej istej JVM ako testovaná aplikácia. Komponenty hľadá podľa mena (`setName`), čo je pre Swing to isté ako `data-testid` na webe. Preto majú všetky polia a tlačidlá v stand-in appke mená typu `ORDER.ORDER_NO` alebo `TOOLBAR.SAVE`.

Čo treba vedieť:

- Podpora je len komunitná, žiadny vendor. Posledné vydanie na Maven Central je 3.17.1 zo septembra 2020. Repozitár nie je archivovaný (posledný push január 2026, okolo 130 otvorených issues). Nová funkcia sa dá čakať ťažko, ale pre Swing nie je veľmi čo dopĺňať.
- Funguje to len pre našu Swing appku. Reálne Oracle Forms to neotvorí, pretože bežia ako samostatný proces a ich komponenty nie sú obyčajné Swing komponenty v našej JVM.

Čo prichádza do úvahy pre reálne Forms:

| Nástroj | Cena | Ako to funguje | Podpora |
|---------|------|----------------|---------|
| Java Access Bridge | zadarmo, súčasť JDK | číta accessibility strom Java klienta, len Windows | komunita |
| SikuliX / OculiX | zadarmo | rozpoznávanie obrázkov na obrazovke, OculiX sa aktívne vyvíja | komunita |
| TestComplete | platený | priama podpora Oracle Forms a Java aplikácií | SmartBear |

Pri zmene nástroja sa mení len jedna trieda, `FormsDriver`. `DesktopSteps` aj scenáre ostávajú rovnaké.

Úprimne k tomu, čo to dokazuje a čo nie:

- Ukazuje to cross-app tok (web → desktop → web modul → desktop → ...), zdieľanie dát cez `ScenarioContext` a to, ako oddeliť driver vrstvu od krokov a scenárov.
- Nedokazuje to kompatibilitu s Oracle Forms. Swing aplikácia je naša, takže AssertJ Swing sa do nej dostane cez Java objekty v tom istom JVM. Reálne Forms bežia ako samostatný proces (Java Web Start alebo FSAL, Forms Standalone Launcher) a ich komponenty nie sú bežné Swing komponenty, ktoré by sa dali nájsť podľa mena.

Čo bude pri reálnych Forms pravdepodobne treba:

- Java Access Bridge (JAB). Forms klient je Java, takže cez accessibility API sa dajú čítať a ovládať položky podľa accessible name. Na Windows sa zapína cez `jabswitch -enable`. Je to najbližšie k „lokátorom“, ale treba overiť, čo konkrétna verzia Forms cez JAB vystavuje.
- SikuliX alebo jeho fork OculiX. Rozpoznávanie obrázkov a OCR na obrazovke. Funguje s čímkoľvek, ale je citlivé na rozlíšenie, tému a fonty.
- TestComplete (platený). Má priamu podporu Oracle Forms a Java aplikácií, rieši to za nás, ale stojí licencie.

Ktorá z týchto ciest sa ujme, treba skúsiť na reálnej Forms obrazovke z projektu. Dobrá správa: vďaka driver vrstve sa vymení len `FormsDriver` (napríklad za JAB alebo SikuliX implementáciu), `DesktopSteps` a scenáre ostanú rovnaké. Accessible names sú v stand-in appke nastavené práve preto, aby sa dala skúsiť aj cez JAB.

