# Testovacie scenáre

Prehľad scenárov, ktoré demo pokrýva. Každý má ID, aby sa naň dalo odkazovať z kódu (`@DisplayName("OFB-01 ...")`), z reportu aj z Jiry.

| ID | Názov | Aplikácia | Typ | Automatizovaný | Test |
|----|-------|-----------|-----|----------------|------|
| OFB-01 | Objednávka z e-shopu je viditeľná v back-office | OFBiz e-shop + Order Manager | cross-app, smoke | áno | `OrderCrossAppTest` |
| OFB-02 | Vyhľadanie existujúceho zákazníka podľa priezviska | OFBiz Party Manager | smoke | áno | `PartySearchTest` |
| OFB-03 | Zákazník založený v back-office sa prihlási do e-shopu | OFBiz Party Manager + e-shop | cross-app, regression | áno | `NewCustomerCrossAppTest` |
| OFB-04 | Prihlásenie neexistujúceho používateľa (back-office aj e-shop) | OFBiz | negative | áno | `LoginNegativeTest` |
| OFB-05 | Zrušená objednávka má v e-shope stav Cancelled | OFBiz Order Manager + e-shop | cross-app | nie, zatiaľ manuálne | – |
| DSK-01 | Od objednávky v e-shope po naplánovanú dodávku (web, desktop, moduly) | OFBiz e-shop + desktop (Forms stand-in) + web moduly + Order Manager | cross-app, desktop | áno | `OrderToDeliveryCrossAppTest` |
| DSK-02 | FRM hlášky: prázdny dopyt, neexistujúca objednávka, Uložiť bez zmien | desktop (Forms stand-in) | negative, desktop | áno | `DesktopValidationTest` |
| DSK-03 | Schválenie je zamietnuté, kým riadok nemá záznam o certifikácii z webového modulu | e-shop + desktop + web modul | cross-app, negative | áno | `ApprovalRuleCrossAppTest` |
| DSK-04 | Back-office ukazuje dátum doručenia ešte pred naplánovaním (zámerne padá) | e-shop + desktop + modul + Order Manager | zamerne-padajuci | áno, len na ukážku pádu | `ZamernePadajuciDemoTest` |
| PC-01 | Majiteľ, zviera a návšteva, potom nájdenie cez vyhľadávanie | PetClinic | smoke | áno | `OwnerPetVisitTest` |
| PC-02 | Formulár majiteľa ukáže chyby pri zlých údajoch | PetClinic | negative | áno | `OwnerValidationTest` |
| PC-03 | Hľadanie neexistujúceho majiteľa | PetClinic | negative | áno | `OwnerValidationTest` |

Automatizovaných je 11 z 12 (DSK-04 beží len na požiadanie). Tagy (`smoke`, `regression`, `negative`, `cross-app`, `ofbiz`, `petclinic`, `desktop`, `zamerne-padajuci`) sú priamo v kóde, takže sa dá spustiť len časť, napr. `./mvnw test -Dgroups=smoke`.

Prostredia:

- OFBiz lokálne (default, `scripts/start-ofbiz.sh`):
  - e-shop: https://localhost:8443/ecommerce/control/main
  - back-office: https://localhost:8443/ordermgr/control/main
- OFBiz verejné demo (`-Dofbiz.env=public`): https://demo-stable.ofbiz.apache.org/ecommerce/control/main a /ordermgr/control/main (koreň domény vracia 404, preto vždy celé URL)
- PetClinic: lokálne na http://localhost:8081 (`scripts/start-petclinic.sh`)
- Desktop app (Forms stand-in): spúšťa ju test sám, číta a zapisuje do databázy lokálneho OFBiz cez `jdbc:derby://localhost:1527/ofbiz`. S verejným demom nejde, tam sa DSK testy preskočia.
- Web moduly (vlastné Java moduly v štýle TSM, `sk.demo.modules`): štartuje ich test sám v tej istej JVM na http://localhost:8090 (`modules.url`). Pracujú nad tou istou databázou ako desktop app.

---

## OFB-01 Objednávka z e-shopu je viditeľná v back-office

Cieľ: overiť tok cez dve aplikácie. Zákazník objedná v e-shope a back-office vidí tú istú objednávku. Na projekte to zodpovedá situácii „založím v module A, overím v module B“.

Predpoklady:
- účet `DemoCustomer` / `ofbiz` (verejný demo účet, má uloženú adresu)
- admin `admin` / `ofbiz` pre back-office
- produkt GZ-2644 Round Gizmo je na sklade

Kroky:
1. E-shop: prihlásiť sa ako DemoCustomer.
2. Otvoriť produkt Round Gizmo a dať ho do košíka.
3. V košíku kliknúť na Check out.
4. Krok 1 (adresa): nechať predvolenú, Next.
5. Krok 2 (doprava): UPS Ground, Next.
6. Krok 3 (platba): Mail Check/Money Order (offline), Continue to Final Order Review.
7. Krok 4: Submit Order. Zapamätať si číslo objednávky (napr. WSCO10012).
8. Back-office (iný používateľ, iná session): otvoriť Order Manager a detail objednávky podľa čísla.

Očakávaný výsledok:
- e-shop ukáže Order Confirmation s číslom objednávky
- v back-office existuje „Sales Order Nbr <číslo>“ so stavom Created
- v položkách je GZ-2644 a zákazník je DemoCustomer

Poznámka: číslo objednávky si medzi aplikáciami posúva `ScenarioContext`.

## OFB-02 Vyhľadanie existujúceho zákazníka podľa priezviska

Cieľ: základný smoke test back-office obrazovky so search formulárom a gridom výsledkov (typ obrazovky, ktorý je v EBS všade).

Predpoklady: admin je prihlásený do Party Managera.

Kroky:
1. Party Manager, Find Party.
2. Last Name = „Customer“, Search.

Očakávaný výsledok:
- grid má aspoň 3 riadky
- riadok DemoCustomer má meno „Customer, Demo“

## OFB-03 Zákazník založený v back-office sa prihlási do e-shopu

Cieľ: druhý cross-app tok, opačným smerom ako OFB-01. Dáta vznikajú v back-office a používajú sa v e-shope.

Predpoklady: admin v Party Manageri. Údaje zákazníka sa generujú unikátne pri každom behu (`CustomerData.random()`).

Kroky:
1. Party Manager, Create Customer.
2. Vyplniť meno, priezvisko, adresu, mesto, PSČ, krajinu (SVK), e-mail, login a heslo, obchod „OFBiz E-Commerce Store“. Save.
3. Find Party podľa priezviska.
4. V e-shope sa prihlásiť novým loginom a heslom.

Očakávaný výsledok:
- Find Party nájde práve vytvoreného zákazníka („<Priezvisko>, Matej“)
- e-shop ukáže „Welcome Matej <Priezvisko>!“

## OFB-04 Prihlásenie neexistujúceho používateľa

Cieľ: negatívny test prihlásenia v oboch aplikáciách.

Predpoklady: žiadne. Používa sa náhodné meno `nobody<čas>`.

Kroky:
1. Back-office (Party Manager): zadať neexistujúci login a ľubovoľné heslo, Login.
2. E-shop: to isté.

Očakávaný výsledok:
- back-office ostane na prihlasovacej stránke, odkaz Logout sa neobjaví
- e-shop ukáže chybovú hlášku „The Following Errors Occurred“ a ostane na prihlásení

Prečo neexistujúci používateľ: OFBiz po neúspešných pokusoch zablokuje účet na 5 minút. Pri prvej verzii testu so zlým heslom pre DemoCustomer sa zablokoval a padli všetky ďalšie testy, ktoré ho používajú. Na zdieľanom serveri sa to môže stať aj kvôli niekomu inému, preto `ShopSteps` v takom prípade hneď skončí so zrozumiteľnou chybou.

Nález pre tím: back-office pri zlom prihlásení nezobrazí žiadnu hlášku, len znova prázdny formulár. V reálnom projekte by som to nahlásil ako UX bug.

## OFB-05 Zrušená objednávka má v e-shope stav Cancelled (manuálne)

Cieľ: zmena stavu v back-office sa prejaví v e-shope.

Predpoklady: existuje objednávka z OFB-01.

Kroky:
1. Back-office: detail objednávky, Cancel Order.
2. E-shop: Order History, nájsť objednávku.

Očakávaný výsledok: stav objednávky je Cancelled v oboch aplikáciách.

Prečo zatiaľ nie je automatizovaný: na verejnom deme by sme rušili objednávky, ktoré môžu patriť iným ľuďom. S lokálnym OFBiz to už nehrozí, ostáva preskúmať ešte jedno potvrdenie pri zrušení. Je to dobrý kandidát na ďalší krok.

## DSK-01 Od objednávky v e-shope po naplánovanú dodávku

Cieľ: dlhý tok cez viac systémov, ktorý sa drží poradia z reálneho projektu: web → desktop → web modul → desktop → web modul → desktop → web modul → desktop → web. Desktop app tu hrá Oracle Forms (viď [architektúra](architektura.md#oracle-forms-a-desktop-stand-in)), web moduly hrajú naše Java/Spring moduly.

Predpoklady:
- lokálny OFBiz beží (`scripts/start-ofbiz.sh`), port 1527 je otvorený
- je k dispozícii displej (na Linuxe bez GUI `xvfb-run -a`)
- účty ako pri OFB-01

Kroky:
1. E-shop: DemoCustomer objedná Round Gizmo (rovnako ako OFB-01). Číslo objednávky ide do `ScenarioContext`.
2. Desktop: v Navigátore otvoriť „Objednávky odberateľov“, F11 (zadať dopyt), číslo objednávky, Ctrl+F11 (vykonať dopyt). Skontrolovať zákazníka, stav „Vytvorená“, jeden riadok v mriežke a „Záznam: 1/1“.
3. Desktop: sklad z LOV („Web Store“), požadovaný dátum priamo v mriežke, „Údaje riadku...“ (uvoľniť do logistiky: Áno, priorita, týždeň, dopravca a typ dopravy z LOV, miesto nakládky), Ctrl+S.
4. Modul certifikácie (web): záznam o certifikácii pre riadok 1, uložiť.
5. Desktop: Schváliť. Stav sa zmení na „Schválená“.
6. Desktop: Súbor, Zmeniť oprávnenie, „Logistika – Plánovanie“. Požiadavky, odoslať program „DEMO – Generuj plánované dodávky“ s parametrami, počkať na stav „Dokončené“ (beží na pozadí, tabuľka sa obnovuje tlačidlom).
7. Modul plánovania (web): plánovaná dodávka je v zozname, v stave „neplánovaná“. Harmonogram na vybraný deň ešte nemá sloty.
8. Desktop: odoslať „DEMO – Generuj sloty“ a počkať na dokončenie.
9. Modul plánovania (web): v harmonograme vybrať dodávku (radio), kliknúť na voľný slot 16:00. Modul ukáže potvrdenie a detail dodávky ukáže stav „naplánovaná“, slot a dopravcu.
10. Desktop: oprávnenie späť na „Predaj“, v objednávke záložka „Referenčné doklady“ ukazuje naplánovanú dodávku.
11. Back-office: detail objednávky.

Očakávaný výsledok:
- desktop po uložení ukáže „FRM-40400: Transakcia dokončená: použitých a uložených záznamov: 1.“
- modul certifikácie ukáže „Všetky zmeny v dokladoch boli úspešne uložené“
- v back-office je objednávka „Approved“, „Estimated Delivery Date“ je deň slotu (formát „Dec 9, 2026“) a v Notes je interná poznámka s číslom dodávky, slotom a dopravcom

Poznámka: screenshoty desktop okna sú v Allure reporte pri jednotlivých krokoch. Dáta medzi systémami sa posúvajú cez `ScenarioContext` (číslo objednávky, číslo plánovanej dodávky) a cez zdieľanú databázu (tabuľky `XXD_*`).

## DSK-02 FRM hlášky v desktop aplikácii

Cieľ: chybové hlášky Forms obrazovky. V reálnych Forms sa testuje práve toto: FRM hlášky v stavovom riadku.

Kroky:
1. Desktop: otvoriť Objednávky, F11 a hneď Ctrl+F11 s prázdnym číslom objednávky.
2. Dopyt na číslo NOPE404.
3. Uložiť bez zmien.

Očakávaný výsledok:
- po kroku 1: „FRM-40202: Pole musí byť vyplnené.“
- po kroku 2: „FRM-40350: Dopyt nevrátil žiadne záznamy.“, „Záznam: 0/0“, prázdny stav
- po kroku 3: „FRM-40401: Žiadne zmeny na uloženie.“

## DSK-03 Schválenie potrebuje záznam o certifikácii z webového modulu

Cieľ: pravidlo, ktoré prechádza cez dva systémy. Riadok uvoľnený do logistiky sa nedá schváliť, kým v module certifikácie nie je záznam. Presne takéto väzby medzi desktopom a webom sa na projekte ťažko hľadajú ručne.

Kroky:
1. E-shop: objednávka Round Gizmo.
2. Desktop: načítať objednávku, sklad z LOV, uvoľniť riadok do logistiky, uložiť.
3. Desktop: Schváliť.
4. Modul certifikácie: pridať záznam o certifikácii.
5. Desktop: Schváliť znova.

Očakávaný výsledok:
- po kroku 3: „FRM-40735: Riadok 00001 ide do logistiky, ale nemá záznam o certifikácii...“, stav ostane „Vytvorená“
- po kroku 5: „Objednávka ... bola schválená.“, stav „Schválená“

## DSK-04 Zámerne padajúci test (ukážka reportu)

Cieľ: ukázať, čo report zachytí pri páde. Test po schválení čaká v back-office dátum doručenia, ktorý ešte nikto nenastavil (nastaví ho až plánovací modul). Padne na assertion a v Allure ostane screenshot prehliadača, Playwright trace, video a screenshot desktop okna.

V bežných behoch je vylúčený tagom `zamerne-padajuci` (`excludedGroups` v `pom.xml`). Spustí sa takto:

```bash
./mvnw test -Dgroups=zamerne-padajuci -DexcludedGroups=none -Dretries=0
```

## PC-01 Majiteľ, zviera a návšteva, potom nájdenie cez vyhľadávanie

Cieľ: typický CRUD tok v Spring aplikácii (podobný stack ako TSM a ďalšie interné moduly).

Predpoklady: PetClinic beží lokálne. Ak nebeží, testy sa preskočia (SKIPPED), nespadnú.

Kroky:
1. Add Owner: meno, unikátne priezvisko, adresa, mesto, telefón (10 číslic).
2. Add New Pet: Rex, 2020-05-01, dog.
3. Add Visit pre Rexa: „Ročná prehliadka“.
4. Find Owners podľa priezviska.

Očakávaný výsledok:
- po uložení sa ukáže Owner Information s celým menom
- Rex je v zozname zvierat, návšteva je v jeho tabuľke návštev
- vyhľadanie podľa priezviska otvorí rovno detail majiteľa s Rexom

## PC-02 Formulár majiteľa ukáže chyby pri zlých údajoch

Kroky:
1. Add Owner: priezvisko prázdne, telefón „12ab“, zvyšok vyplnený.
2. Add Owner.

Očakávaný výsledok:
- pri priezvisku je „must not be blank“
- pri telefóne je hláška o 10-ciferných číslach
- pri mene chyba nie je

## PC-03 Hľadanie neexistujúceho majiteľa

Kroky: Find Owners, priezvisko, ktoré neexistuje.

Očakávaný výsledok: hláška „has not been found“.
