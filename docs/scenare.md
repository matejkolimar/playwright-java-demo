# Testovacie scenáre

Prehľad scenárov, ktoré demo pokrýva. Každý má ID, aby sa naň dalo odkazovať z kódu (`@DisplayName("OFB-01 ...")`), z reportu aj z Jiry.

| ID | Názov | Aplikácia | Typ | Automatizovaný | Test |
|----|-------|-----------|-----|----------------|------|
| OFB-01 | Objednávka z e-shopu je viditeľná v back-office | OFBiz e-shop + Order Manager | cross-app, smoke | áno | `OrderCrossAppTest` |
| OFB-02 | Vyhľadanie existujúceho zákazníka podľa priezviska | OFBiz Party Manager | smoke | áno | `PartySearchTest` |
| OFB-03 | Zákazník založený v back-office sa prihlási do e-shopu | OFBiz Party Manager + e-shop | cross-app, regression | áno | `NewCustomerCrossAppTest` |
| OFB-04 | Prihlásenie neexistujúceho používateľa (back-office aj e-shop) | OFBiz | negative | áno | `LoginNegativeTest` |
| OFB-05 | Zrušená objednávka má v e-shope stav Cancelled | OFBiz Order Manager + e-shop | cross-app | nie, zatiaľ manuálne | – |
| DSK-01 | Objednávka z e-shopu, dispečing v desktope, kontrola v back-office | OFBiz e-shop + desktop (Forms stand-in) + Order Manager | cross-app, desktop | áno | `OrderDesktopCrossAppTest` |
| DSK-02 | Neexistujúca objednávka a Save bez záznamu v desktope | desktop (Forms stand-in) | negative, desktop | áno | `DesktopValidationTest` |
| PC-01 | Majiteľ, zviera a návšteva, potom nájdenie cez vyhľadávanie | PetClinic | smoke | áno | `OwnerPetVisitTest` |
| PC-02 | Formulár majiteľa ukáže chyby pri zlých údajoch | PetClinic | negative | áno | `OwnerValidationTest` |
| PC-03 | Hľadanie neexistujúceho majiteľa | PetClinic | negative | áno | `OwnerValidationTest` |

Automatizovaných je 9 z 10. Tagy (`smoke`, `regression`, `negative`, `cross-app`, `ofbiz`, `petclinic`, `desktop`) sú priamo v kóde, takže sa dá spustiť len časť, napr. `./mvnw test -Dgroups=smoke`.

Prostredia:

- OFBiz lokálne (default, `scripts/start-ofbiz.sh`):
  - e-shop: https://localhost:8443/ecommerce/control/main
  - back-office: https://localhost:8443/ordermgr/control/main
- OFBiz verejné demo (`-Dofbiz.env=public`): https://demo-stable.ofbiz.apache.org/ecommerce/control/main a /ordermgr/control/main (koreň domény vracia 404, preto vždy celé URL)
- PetClinic: lokálne na http://localhost:8081 (`scripts/start-petclinic.sh`)
- Desktop app (Forms stand-in): spúšťa ju test sám, číta a zapisuje do databázy lokálneho OFBiz cez `jdbc:derby://localhost:1527/ofbiz`. S verejným demom nejde, tam sa DSK testy preskočia.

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

## DSK-01 Objednávka z e-shopu, dispečing v desktope, kontrola v back-office

Cieľ: tok web → desktop → web, teda to, čo nás čaká s EBS: objednávka vznikne na webe, niekto ju spracuje vo Forms obrazovke a výsledok sa kontroluje znova na webe. Desktop app tu hrá Oracle Forms (viď [architektúra](architektura.md#oracle-forms-a-desktop-stand-in)).

Predpoklady:
- lokálny OFBiz beží (`scripts/start-ofbiz.sh`), port 1527 je otvorený
- je k dispozícii displej (na Linuxe bez GUI `xvfb-run -a`)
- účty ako pri OFB-01

Kroky:
1. E-shop: DemoCustomer objedná Round Gizmo (rovnako ako OFB-01). Číslo objednávky ide do `ScenarioContext`.
2. Desktop: do poľa Order No. zadať číslo objednávky a stlačiť F8 (Execute Query).
3. Skontrolovať, že sa načítal zákazník DemoCustomer a stav Created, v stavovom riadku „Record: 1/1“.
4. Kliknúť na tlačidlo „…“ pri poli Warehouse (LOV), do filtra napísať „Web Store“, Enter, vybrať jediný riadok, OK.
5. Delivery date: dnes + 3 dni vo formáte YYYY-MM-DD.
6. Dispatch note: text s diakritikou a časovou značkou, aby bol unikátny.
7. Save (Ctrl+S).
8. Back-office: otvoriť detail objednávky.

Očakávaný výsledok:
- desktop ukáže „FRM-40400: Transaction complete: 1 records applied and saved.“
- v back-office je pri ship group „Estimated Delivery Date“ nastavený na zadaný dátum (formát „Dec 9, 2026“)
- v sekcii Notes je naša poznámka ako „Internal Note (Not Printed)“

Poznámka: screenshoty desktop okna (načítané, pred uložením, uložené) sú v Allure reporte pri jednotlivých krokoch.

## DSK-02 Neexistujúca objednávka a Save bez záznamu

Cieľ: chybové hlášky Forms obrazovky. V reálnych Forms sa testuje práve toto: FRM hlášky v stavovom riadku.

Kroky:
1. Desktop: Order No. = NOPE404, F8.
2. Save bez načítaného záznamu.

Očakávaný výsledok:
- po kroku 1: „FRM-40350: Query caused no records to be retrieved.“, „Record: 0/0“, prázdny stav
- po kroku 2: „FRM-40401: No changes to save.“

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
