# Playwright + Java: zásady, ktorých sa držíme

Zdroje: dokumentácia Playwright for Java (playwright.dev/java, hlavne Best Practices, Locators, Assertions, Auth, Trace viewer, JUnit), repozitár microsoft/playwright-java a to, čo sme si overili priamo na OFBiz deme.

## Čakanie

- Žiadne `Thread.sleep` ani `page.waitForTimeout` v testoch. Playwright pred každou akciou sám čaká, kým je element viditeľný, stabilný, povolený a prijíma kliky (auto-waiting).
- Asercie cez `assertThat(locator)` z `PlaywrightAssertions` (web-first). Opakujú sa, kým neplatia alebo nevyprší timeout. Klasické `assertEquals(locator.innerText(), ...)` sa vyhodnotí raz a pri pomalej stránke padne.
- Keď stránka niečo robí na pozadí (POST formulára, XHR), čakáme na konkrétny signál: `waitForURL`, `waitForResponse` alebo asercia na výsledok. Napr. ParaBank ukáže „Account Opened!“ skôr, než XHR doplní číslo účtu. Assert na číslo účtu to vyrieši.

## Izolácia

- Každý test má nový `BrowserContext`. Je to ako nový anonymný profil prehliadača, vytvorí sa za milisekundy.
- Testy na seba nespoliehajú a nezáleží na poradí. Čo test potrebuje, to si pripraví (alebo dostane cez fixture).
- Dva používatelia v jednom teste (zákazník a admin) majú každý svoj kontext, takže sa im nemiešajú cookies.

## Prihlásenie raz, nie v každom teste

`AdminSession` sa raz prihlási, uloží cookies cez `context.storageState(...)` do `target/.auth/ofbiz-admin.json` a ďalšie testy otvoria kontext s týmto stavom. Súbor sa obnoví po 15 minútach. `.auth/` je v `.gitignore`, lebo obsahuje session.

Pozor na aplikácie, kde má každý modul svoju session (OFBiz: ordermgr a partymgr). Do storageState treba prihlásiť všetky moduly, ktoré test používa.

## Testovacie dáta

- Každý beh generuje unikátne hodnoty (`TestData.unique()`, `CustomerData.random()`). Na zdieľanom prostredí sa testy nebijú a dajú sa pustiť znova bez upratovania.
- Builder s defaultmi, test mení len to, o čom je (`OwnerData.random().withTelephone("12ab")`).
- Negatívne testy prihlásenia robíme s neexistujúcim používateľom, aby sme nezablokovali reálny účet.

## Tagy

JUnit `@Tag`: `smoke`, `regression`, `negative`, `cross-app`, `ofbiz`, `petclinic`.

```bash
./mvnw test -Dgroups=smoke
./mvnw test -Dgroups="ofbiz & !cross-app"
./mvnw test -Dtest=OrderCrossAppTest
```

Smoke má byť krátky (pár minút) a púšťať sa pri každom deployi. Regression v noci.

## Lokátory

Detail je v [lokatory.md](lokatory.md). V skratke: role a labely, lokátory len v page objects, žiadne XPath kópie z DevTools.

## Codegen a ladenie

```bash
# nahrávanie klikov a návrh lokátorov
./mvnw -q test-compile exec:java -Dexec.args="codegen --ignore-https-errors https://localhost:8443/ecommerce/control/main"

# test s Inspectorom (krokovanie, pick locator)
PWDEBUG=1 ./mvnw test -Dtest=PartySearchTest -Dretries=0

# viditeľný prehliadač a spomalenie
./mvnw test -Dheadless=false -Dslowmo.ms=300 -Dtest=OwnerPetVisitTest
```

Codegen používame na rýchle zistenie lokátora. Vygenerovaný kód sa potom prepíše do page objectu.

## Trace, screenshoty, video

Pri páde sa uloží všetko, pri úspechu nič (šetrí miesto a čas). Viac v [reporting.md](reporting.md).

## Paralelne a v CI

- Playwright objekty nie sú thread-safe. Jeden Playwright na vlákno (u nás na testovú triedu).
- V CI headless, browsery cachované, `install --with-deps` doinštaluje systémové knižnice.
- Workflow: [docs/ci/ui-tests.yml](ci/ui-tests.yml) (do `.github/workflows/` ho treba dať s tokenom, ktorý má scope `workflow`). Beží na push, PR, ručne (s výberom tagov a prostredia local/public) a ráno v pracovné dni. Defaultne si na runneri postaví vlastný OFBiz (Java 17, inštalácia je v cache, takže od druhého behu len reset a štart) a testy pustí pod `xvfb-run`, aby mala desktop app displej. Allure report ide ako artifact. Trace a videá sa nahrajú len pri páde.

## Verzie

Playwright drží verzie prehliadačov k verzii knižnice. Po zmene `playwright.version` v `pom.xml` treba znova `install chromium`. Pri update sa oplatí prečítať release notes, občas pribudne nová asercia alebo lokátor.

## Čo by sme mohli doplniť neskôr

- Oficiálne JUnit fixtures `@UsePlaywright` (zatiaľ experimentálne v playwright-java). Naša `BaseTest` robí to isté a navyše trace/video pri páde.
- API volania na prípravu dát (`APIRequestContext`), ak sa na projekte nejaké API objaví. Teraz je dohodnuté len UI.
- Vizuálne porovnanie screenshotov. Na EBS skôr nie, veľa dynamického obsahu.
