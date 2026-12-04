# Lokátory: ako vyberáme a ukladáme elementy

## Poradie, ktoré používame

Podľa odporúčania Playwrightu, od najlepšieho:

1. `getByRole(...)` s menom. Napr. `getByRole(BUTTON, name="Login")`. Hľadá element tak, ako ho vidí používateľ a čítačka obrazovky. Prežije zmenu CSS aj layoutu.
2. `getByLabel("Last Name")`. Pre polia formulára, ak má `<label for=...>`.
3. `getByText(...)`, `getByPlaceholder(...)`. Pre texty a hlášky.
4. `getByTestId("order-number")`. Atribút `data-testid` pridaný vývojármi. Najstabilnejší, ale treba oň požiadať.
5. CSS: `#lastName`, `[name=USER_EMAIL]`, `input[name=shipping_method][value='GROUND@UPS']`. Keď predošlé nejdú.
6. XPath. Len výnimočne. V projekte je jediný: `xpath=..` (rodič chybovej hlášky v e-shope).

Prečo nekopírovať XPath z DevTools: `/html/body/div[3]/div[2]/table/tbody/tr[5]/td[2]/input` sa rozbije pri prvej zmene layoutu a z neho nikto nevyčíta, čo je to za pole.

## Kde lokátory žijú

Len v page objects (`src/test/java/.../pages`). Ako `private final Locator` v konštruktore alebo ako metóda, ak lokátor potrebuje parameter:

```java
public Locator row(String text) {
    return resultRows().filter(new Locator.FilterOptions().setHasText(text));
}
```

Testy a kroky lokátory nepoznajú. Keď sa zmení obrazovka, opravuje sa jedno miesto.

## Ako na nové lokátory

- Codegen: otvorí prehliadač, klikáš a on navrhuje lokátory.
  `./mvnw -q test-compile exec:java -Dexec.args="codegen --ignore-https-errors https://localhost:8443/ecommerce/control/main"`
- Pick locator v Trace Vieweri alebo v Playwright Inspectore (`PWDEBUG=1 ./mvnw test -Dtest=...`).
- ARIA snapshot: `page.locator("form").ariaSnapshot()` vypíše role a mená všetkých prvkov. Takto sme zistili, ktoré polia v OFBiz majú použiteľné labely.

## Dynamické ID, opakované labely, gridy

- ID s číslom alebo hashom (`ListParty_partyId_o_0`, `j_idt123`, `N45`) nepoužívame. Radšej role, label alebo stabilný `name` atribút.
- Riadok v gride hľadáme podľa obsahu, nie podľa poradia: `rows.filter(hasText("DemoCustomer"))`.
- Ak label nie je unikátny (OFBiz Create Customer má 4× „Phone Number“), použijeme `name` atribút vo vnútri formulára: `form.locator("[name=USER_EMAIL]")`.
- Vnorené tabuľky: `table.basic-table > tbody > tr`, len priami potomkovia, inak chytíš aj riadky vnútorných layout tabuliek.
- Regex v lokátoroch a aserciách vyhodnocuje JavaScript. `Pattern.quote()` (`\Q...\E`) tam nefunguje, takže assert padne, aj keď text na stránke je. Na presný text stačí obyčajný string.

## Iframes

Na OFBiz deme žiadne nie sú. Ak budú (APEX modálne dialógy sú iframe), ide sa cez `page.frameLocator("iframe[title='...']").getByRole(...)`. Playwright cez frame čaká aj auto-waituje rovnako.

## Čo sme našli na OFBiz (quirks)

- Cookie okno sa ukáže asi sekundu po načítaní a prekryje stránku. OFBiz používa odkazy `javascript:submitForm(...)`, takže prekrytý klik sa „stratí“ bez chyby. Rieši to `CookieConsent.acceptIfShown()`.
- Na login stránke je skrytý druhý formulár (Forgot password) s rovnakým `name=USERNAME`. `getByRole(TEXTBOX, "User Name", exact)` ho preskočí.
- Heslo v back-office má accessible name „Password Forgot Your Password“. Tam stačí `input[type=password]`.
- Každá back-office aplikácia (ordermgr, partymgr) má vlastnú session. Prihlásenie do jednej neplatí pre druhú.
- Po neúspešných loginoch sa účet zablokuje na 5 minút.
- Add to Cart odošle formulár. Kým sa nedokončí, nová navigácia skončí chybou „interrupted by another navigation“. Čakáme na `waitForURL(.../additem)`.
- „Order Nbr“ a číslo objednávky sú v rôznych elementoch bez ID. Číslo sa číta regexom z textu stránky. Presne tu by pomohol `data-testid`.

## Treba od vývojárov ID / data-testid?

Na začiatok netreba. Časom áno, ale len na konkrétnych miestach.

Väčšina vecí sa dá chytiť cez role a labely. Pomoc od vývojárov dáva zmysel tam, kde:

- element nemá žiadny čitateľný text ani label (ikony, čísla dokladov, stavy),
- texty sa menia podľa jazyka (SK/EN) a test by sa musel prepínať,
- gridy a riadky sa generujú dynamicky a ID sa pri každom renderi mení,
- rovnaký label je na obrazovke viackrát.

Pre naše vlastné Java/Spring moduly (TSM, vážny systém, Trvalá udržateľnosť) je pridanie `data-testid` lacné, ide to do šablón. Pri Oracle EBS a APEX je to iné, viď hypotézy nižšie.

### Šablóna požiadavky pre vývojárov

> Ahoj, pre automatické UI testy by sme potrebovali stabilné identifikátory na pár miestach. Nemení to vzhľad ani správanie, je to len atribút v HTML.
>
> Čo: atribút `data-testid` (prípadne stabilné `id`, ak už ho máte).
>
> Pomenovanie: `obrazovka-prvok[-typ]`, malými písmenami, pomlčky, bez čísel z databázy. Napr.:
> - `order-detail-number` (číslo objednávky v detaile)
> - `order-detail-status`
> - `vehicle-weighing-gross-input` (pole brutto váhy)
> - `vehicle-weighing-save-btn`
> - `orders-grid` na tabuľke a `orders-grid-row` na riadku, riadok ideálne aj s `data-row-key="<obchodný kľúč>"`
>
> Kde (prvá dávka): [zoznam 5–10 obrazoviek a prvkov podľa scenárov]
>
> Čo nemeniť: hodnotu atribútu pri redizajne. Ak prvok zanikne, dajte vedieť.
>
> Labely: ak formulár používa `<label>`, prosím prepojiť `for=` s `id` inputu. Pomáha to aj prístupnosti.
>
> Vďaka!

### EBS a APEX (hypotézy, treba overiť na ich prostredí)

- Oracle EBS R12 HTML stránky (OAF): ID sa generujú z názvov regiónov a itemov v definícii stránky (napr. `PoNumber`). Bývajú stabilné medzi releasmi, ale vývojár ich bežne nemení. Pre custom stránky sa dá dohodnúť pomenovanie. Personalizácie (OA Personalization) môžu ID ovplyvniť.
- Oracle Forms: nie je to HTML, Playwright ho nevidí. Mimo tohto dema.
- Oracle APEX: každý item má statické ID `P<číslo stránky>_<NÁZOV>` (napr. `P10_CUSTOMER_NAME`). Sú stabilné, kým sa nepremenuje item. Regióny a tlačidlá dostanú stabilné ID, len ak im vývojár vyplní Static ID. Interaktívne gridy a modálne dialógy (iframe) budú potrebovať Static ID na regióne. Toto je jednoduchá požiadavka pre APEX vývojárov.
