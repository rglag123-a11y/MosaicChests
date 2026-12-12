# MosaicChests 0.5.2 — nowa mityczna i male waniliowe blaze rody

Autor: `przek0nanie_`. **Paper 1.21.4 / Java 21**. Modele i interakcje testuj najpierw klientem **Java 1.21.4**.

To juz nie tylko dekoracje: kazda postawiona pozycja ma wlasna nazwe, config, pule nagrod i klucz. Zachowane sa wszystkie modele, w tym oryginalne: `gold`, `epicka`, `legendarna`, `mityczna`. MosaicItems pozostaje na **0.5.0**, osobny JAR — nadal jedna wspolna paczka zasobow.



## Aktualizacja 0.5.2 — zaakceptowana mityczna z podgladu

- Wgrano dokladnie zatwierdzona geometrie/tekstury nowej mitycznej: zwarta obsydianowa bryla, ciemny karmazyn, kuty demoniczny zamek, krotsze rogi i lancuchy. Skala **1.5 -> 1.41** (-6%); nowy zawias `.125 / .35625`.
- Zamiast wielkich autorskich slupkow krazy **8 malych waniliowych itemow BLAZE_ROD**, skala lokalna `.24`. To natywne `ItemDisplay` z `Material.BLAZE_ROD`; teksture zapewnia klient, a nie sztuczne cylindry. Inna paczka klienta moze naturalnie zmieniac wyglad waniliowego itemu.
- Czaszka jest mniejsza i nizej. Spokojna lawa i ruchoma szczeka zachowane; rant i pasma plynu dopasowane do nowej bryly.
- Swiatlo legendarnej szersze i wyzsze o ok. 22%, zgodnie z zaakceptowanym podgladem; nadal subtelna przezroczysta geometria, nie bloki swiatla ani shaderowy bloom.
- **Epicka wraz z shardami i legendarna geometria/tekstury bez zmian.** Wszystkie 7 typow, wlasne dropy, klucze, oba tryby otwierania i ruletka pozostaja.
- 15 dodatkowych wyswietlaczy maksymalnie dla otwartej mitycznej (8 rodow + 7 czesci lawy/czaszki); sa niezbieralne, niezalezne dla kazdej pozycji i sprzatane po zamknieciu/oddaleniu/usunieciu. Rody pozostaja przy zamknietej skrzyni, gdy gracz jest obok.

### Instalacja 0.5.2

1. Backup i normalne wylaczenie serwera Paper 1.21.4 / Java 21.
2. Podmien poprzedni JAR na **MosaicChests-0.5.2.jar**. Nie zostawiaj dwoch wersji Chests.
3. **Zachowaj caly folder MosaicChests**: configi, `decorations.json`, `crates/`, `categories/`, `key-secret.txt`, assety, znaczniki i backupy.
4. **MosaicItems 0.5.0 pozostaje bez zmian**; nadal dwa osobne JAR-y i jedna wspolna paczka.
5. Uruchom serwer. Po zakonczeniu eksportu/budowy wykonaj **`/mi texturepack`**. Ta wersja wymaga aktualizacji wspolnej paczki. Nie trzeba ponownie stawiac skrzyn.

Przed podmiana nowa migracja zapisuje `backup-mythic-0.5.2-*/`: poprzedni config, zmieniany rejestr pozycji i modele mitycznej / rantu lawy. Juz postawiona standardowa mityczna otrzymuje korekte srodka Y **-0.045 bloku**, aby spod zachowal polozenie. Inne typy nie sa przesuwane. Mniejsze niestandardowe skale nie sa powiekszane. Znacznik `.mythic-v052-applied` zapobiega ponownemu zmniejszaniu/przesuwaniu. Pozniejsze reczne edycje sa zachowane. Nie usuwaj starszych znacznikow/backupow: dawne migracje nadal wspieraja aktualizacje ze starszych wydan. Przy cofaniu zatrzymaj serwer i przywroc razem zapisany config, pozycje i modele oraz pasujacy stary JAR/paczke.

Ustawienia efektow nadal w `chests.yml -> ornaments` (te same przelaczniki, intensywnosc i predkosc co 0.5.1). Po zmianie `/mch texturepack`, albo `/mch reload` i po eksporcie `/mi texturepack`.

**Testy:** dwa czyste przebiegi po **424 testy**. Rzeczywisty builder MosaicItems 0.5.0: **8 profili / 31 definicji Chests**. Podglad 3D: `PODGLAD/modele-0.5.2.html` — ta sama animacja i modele co zaakceptowany, przetestowany podglad. **Nie wykonano live-testu Paper/Minecraft ani renderowania w kliencie gry.** Najpierw sprawdz kopie serwera klientem Java 1.21.4.

---

## Historia 0.5.1 — zaakceptowane modele i nowe efekty


- **Epicka:** zatwierdzony srebrno-fioletowy model z ametystami i krysztalowymi naroznikami; wokol lata **6 prawdziwie wygladajacych amethyst shardow** (wizualne ItemDisplay z `Material.AMETHYST_SHARD`, nie zbieralne dropy). Wyglad shardow pochodzi z paczki klienta.
- **Legendarna:** zatwierdzony bogatszy model ze zlotem, rubinami, perlowymi wkladkami i aksamitnym wnetrzem. Krazy **6 przestrzennych sztabek zlota**.
- Po wyraznym otwarciu legendarnej lagodnie narasta **ciepla, polprzezroczysta zlota poswiata / wachlarz smug** z wnetrza. Efekt jest celowo slaby, nie blysk. Wygasa podczas zamykania. To przezroczysta, jasna geometria; nie stawia blokow LIGHT, nie zmienia oswietlenia swiata i nie wymaga shaderow. Nie gwarantuje shaderowego bloom ani oswietlania terenu.
- **Mityczna:** 8 prostych, dlugich blaze rodow bez galek/obraczek. Nowe ciagle cieniowanie bokow i plaskie jasne konce; nie szachownica. Pozostaje dotychczasowa spokojna lawa i ruchoma szczeka.
- Zadnych nowych mobow, prawdziwych dropow, czasteczek ani modyfikacji blokow. Maksymalnie 6 dodatkowych wyswietlaczy w epickiej, 7 w legendarnej; znikaja po oddaleniu/usunieciu/wylaczeniu. Kazda pozycja ma niezalezna animacje.
- Skale, zapisane pozycje, dropy, klucze i oba tryby otwierania zostaja bez zmian wzgledem 0.5.0. **MosaicItems nadal 0.5.0**, osobny niezmieniony JAR.

### Wgranie 0.5.1

1. Zrob backup i normalnie wylacz serwer.
2. Podmien stary Chests JAR na **MosaicChests-0.5.1.jar**, bez pozostawiania dwoch wersji.
3. Zachowaj caly folder MosaicChests: configi, `crates/`, `categories/`, `decorations.json`, `key-secret.txt`, stare assety, znaczniki i backupy.
4. Uruchom serwer. Po zakonczeniu eksportu/budowy wykonaj **`/mi texturepack`**. Nowe modele/tekstury wymagaja przebudowy wspolnej paczki. MosaicItems 0.5.0 bez zmiany.
5. Nie trzeba ponownie stawiac skrzyn. Najpierw sprawdz kopie serwera klientem Java 1.21.4.

### Backup i ustawienia efektow

Jednorazowa migracja zapisuje stare zmieniane modele (epicka body/lid, legendarna body/lid i blaze rody) do `backup-regal-0.5.1-*/`. Nowe tekstury maja osobne nazwy `_v051`, stare sa zachowane. Nie dotyka pozycji, skal, sekretu ani dropow. Znacznik `.regal-v051-applied` zapobiega nadpisywaniu pozniejszych recznych edycji przy restartach. Przy nowej instalacji modele sa juz aktualne, wiec tworzony jest tylko znacznik. Przy cofaniu zatrzymaj serwer, przywroc zapisane modele i zgodny stary JAR/paczke. Nie kasuj starszych backupow i znacznikow 0.4.1/0.4.2/0.5.0; poprzednie migracje nadal dzialaja przy przeskakiwaniu starych wersji.

W **`chests.yml`**, po zmianie `/mch texturepack` (lub `/mch reload`, a nastepnie `/mi texturepack` po eksporcie):

```yaml
ornaments:
  epic-shards: true
  legendary-gold: true
  legendary-light: true
  light-intensity: 0.45 # 0..1; 0 = brak widocznej poswiaty
  orbit-speed: 1.0     # 0.1..2; mnoznik wolnego krazenia
```

Tekstury przezroczystego swiatla sa w `assets/mosaicchests/textures/block/regal_{ray,halo}_v051.png`. Sa bardzo delikatne (maksymalna alfa 48/255); efekt moze wygladac inaczej przy roznych paczkach/shaderach. Parametr intensity zmienia zasieg/rozmiar smug, nie oswietlenie blokow. Amethyst shardy sa waniliowymi itemami i uzywaja tekstury klienta. Pozostale modele sa dostarczane we wspolnej paczce.

**Testy:** dwa czyste przebiegi po **406 testow**, offline builder MosaicItems 0.5.0: **8 profili / 31 definicji Chests**. Podglad WebGL z aktualnych modeli i PNG: `PODGLAD/modele-0.5.1.html`. **Nie wykonano live-testu Paper/Minecraft ani renderu w kliencie gry.**

---

## Historia 0.5.0 — demoniczna mityczna, spokojna lawa i mniejsze nowe typy


- Mityczna: obsydianowy relikwiarz, pancerne zebra, demoniczny zamek i rogi. Tylne zawiasy dopasowane do nowej geometrii.
- Lawa najpierw wypelnia wnetrze, przelewa sie przez rant, potem powoli splywa trzema polaczonymi, prostymi pasmami. Front opada maksymalnie o 0.014 lokalnej jednostki/tick; na standardowej skali splywa do dolu przez ok. 3 sekundy. Animowana tekstura: 32 klatki po 8 tickow. To wizualne nawiazanie do Minecrafta, nie silnik blokowych plynow.
- Po rozpoczeciu wylewania wynurza sie czaszka z osobno ruchoma dolna szczeka. Osiem mini blaze rodow krazy wokol skrzyni. Bez spawnienia mobow, prawdziwej lawy, uszkadzania blokow i obrazen; efekty to modele, nie czasteczki.
- Po zamknieciu czaszka chowa sie, a pozostaly plyn stopniowo splywa w dol. Efekty sprzatane przy usunieciu pozycji, wylaczeniu i opuszczeniu zasiegu.
- **Astralna, glebinowa i sloneczna maja teraz zamknieta wysokosc 1.5 bloku**, jak gold/epicka/legendarna. Skale wynikaja z faktycznej wysokosci JSON: odpowiednio `1.4142604596346495`, `1.411764705882353`, `1.2581913499344692`. Nie sa po prostu ustawione na te sama skale — zachowuja wlasne proporcje i ozdoby.
- Cztery oryginalne typy nie sa ponownie powiekszane. Zmiana modelu mitycznej dodaje rogi i detale, pozostawiajac jej skale 1.5.

### Historyczna instalacja 0.5.0 — dla 0.5.1 uzyj instrukcji powyzej

1. Zrob kopie i normalnie wylacz serwer.
2. Zastap stary JAR przez **MosaicChests-0.5.0.jar**. Nie zostawiaj dwoch wersji Chests.
3. Zachowaj **caly folder MosaicChests**, w tym `crates/`, `categories/`, `decorations.json`, `key-secret.txt`, configi, znaczniki i backupy. Nie kasuj go dla nowych modeli.
4. **MosaicItems 0.5.0 zostaje bez zmian** — osobny JAR, jedna wspolna paczka.
5. Uruchom serwer. Migracja sama zainstaluje nowy model mitycznej i zmniejszy nowe trzy typy. Po zakonczeniu eksportu/budowy uruchom **`/mi texturepack`**, aby przebudowac/rozeslac wspolna paczke z nowymi assetami. Ta wersja WYMAGA nowej paczki.

### Bezpieczna migracja

Przed nadpisaniem powstaje `backup-demonic-0.5.0-*/`: poprzedni `chests.yml`, zmieniany `decorations.json` i modele body/lid mitycznej. Dla aktualnie postawionych trzech zmniejszanych typow korygowana jest wylacznie wysokosc srodka o `(nowa-skala - stara-skala)/2`, aby spod zachowal polozenie nad ziemia. UUID, swiat, X/Z, kierunek i pozostale pozycje sa zachowane. Mniejsze niz docelowe niestandardowe skale nie sa powiekszane. Dropy i sekrety kluczy nie sa edytowane. Wlasne stare modele mitycznej zostaja w backupie.

Znacznik `.demonic-v050-applied` zapobiega ponownemu przestawianiu przy restartach. Pozniejsze reczne zmiany sa zachowane. Przy cofnieciu na wylaczonym serwerze przywroc razem zapisane configi, rejestr i modele oraz pasujaca stara wersje JAR/paczki. Zachowaj rowniez dawne backupy/znaczniki 0.4.1/0.4.2 — starsze odwracanie powiekszenia nadal dziala przed nowa migracja.

**Testy:** dwa czyste przebiegi po 371 testow; rzeczywisty builder MosaicItems 0.5.0, 8 profili i 29 definicji Chests. To testy offline. **Nie wykonano live-testu Paper/Minecraft** ani testu renderowania przez klienta gry. Najpierw sprawdz kopie serwera na Java 1.21.4. Podglad rzeczywistych JSON/PNG: `PODGLAD/modele-0.5.0.html`.

## Historia 0.4.2 (nie instrukcja instalacji aktualnej wersji)

W 0.4.2 cofnieto powiekszenie czterech oryginalnych typow z 0.4.1. Migracja zachowana dla serwerow aktualizowanych ze starych wydan. Nie ma potrzeby instalowania kolejnych wersji posrednich. Dla 0.5.0 przebuduj paczke, zgodnie z instrukcja powyzej.

---

## Historia 0.4.1 (historyczne, nie instalowac) — powiekszone gold, epicka, legendarna i mityczna

W 0.4.0 powiekszone byly tylko trzy nowe koncepcje. Teraz rowniez cztery oryginalne typy dostaja **skale 1.8 zamiast standardowej 1.5** — o **20% wieksza szerokosc, glebokosc i wysokosc**. Gold zachowuje swoje unoszenie/obrot, a pozostale poprawne tylne zawiasy; podglady dropu, hitbox i efekty mitycznej korzystaja z tej samej powiekszonej skali.

- Dotyczy takze **juz postawionych** skrzyn. Przy zmianie 1.5 → 1.8 srodek kazdej odpowiedniej pozycji jest podnoszony o **0.15 bloku**, aby spod pozostal na tej samej wysokosci nad podlozem. X/Z, yaw, UUID i swiat nie sa zmieniane.
- `astralna`, `glebinowa`, `sloneczna` pozostaja w swoich wiekszych proporcjach z 0.4.0, bez ponownego powiekszania.
- Istniejace skale **1.8 lub wieksze sa zachowane**. Dla mniejszej niestandardowej skali korekta Y wynosi `(1.8 - dotychczasowa skala) / 2`.
- Nie zmieniono zadnego JSON-a ani PNG wzgledem 0.4.0. Nowa czaszka nadal pozostaje; dropy, wagi, klucze, edytor i oba tryby otwierania bez zmian.

### Jednorazowa aktualizacja rozmiaru

Po zwyklym wylaczeniu podmien JAR na **MosaicChests-0.4.1.jar** i zachowaj **caly folder MosaicChests**. Pierwszy start ustawia docelowa skale w `chests.yml` i odpowiednio koryguje Y w `decorations.json`. Oryginaly trafiaja do `backup-size-0.4.1-*/`. Przy ewentualnym cofaniu przywracaj config i rejestr pozycji **razem**, na wylaczonym serwerze.

Znacznik `.size-v041-applied` blokuje ponowne powiekszanie i podnoszenie przy kolejnym starcie. Pozniejsze reczne zmiany wielkosci nie sa co restart nadpisywane. Nie kasuj znacznika bez swiadomego przywrocenia pasujacego backupu. Zgodny ze starszymi migracjami szablon zasobow zachowuje stare wartosci 1.5; pierwsze uruchomienie 0.4.1 wpisuje jawne 1.8 do konfiguracji serwera, takze przy nowej instalacji.

**Z dzialajaca paczka 0.4.0 nie trzeba przebudowywac tekstur** — zmieniaja sie transformacje, nie assety. Jesli pomijasz 0.4.0 i nie masz jeszcze nowych trzech modeli/czaszki, po eksporcie i zakonczeniu budowania wykonaj `/mi texturepack`. MosaicItems **0.5.0** nadal bez zmian, jedna wspolna paczka.

Weryfikacja: dwa czyste przebiegi po **335 testow**. Nowe testy obejmuja wszystkie cztery typy, zachowanie wysokosci spodu, brak powtornego podnoszenia, zachowanie wiekszej skali, nowe typy bez zmian, backup, zachowanie kluczy/dropow oraz przerwanie migracji przy blednym/symlinkowanym rejestrze. **Nie wykonano live-testu Paper/Minecraft**. Najpierw sprawdz na kopii serwera, szczegolnie przy ciasno ustawionych skrzyniach — wieksze modele i hitboxy moga potrzebowac wiecej miejsca.

Aktualny podglad wiekszej kolekcji: `PODGLAD/modele-0.4.1.html` (offline WebGL, nie klient Minecraft).

---

## Historia 0.4.0 — trzy dodatkowe modele, stare zostaja

Dodano do zatwierdzonej kolekcji trzy duze, glebokie skrzynie z prototypu HTML:

| Typ do komendy | Model | Bryla korpusu szer. × gl. | Cechy |
|---|---|---|---|
| `astralna` | Astralny Pryzmat | 2.00 × 1.875 bloku | fiolet, srebrne zebra, krysztalowy zamek |
| `glebinowa` | Skarbiec Glebin | 2.125 × 2.00 bloku | patyna, miedz, perlowe okucia i koral |
| `sloneczna` | Sloneczna Kuznia | 2.00 × 1.875 bloku | ceramika, zloto, bursztyn i boczne wloty |

Wymiary nie obejmuja wystajacych zamkow/uchwytow. W 0.4.0 nowe typy mialy `scale: 2` (w 0.5.0 pomniejszone zgodnie z tabela skal u gory), odstep od podloza 0.25 bloku, wieko na tylnym zawiasie i kat otwarcia 78 stopni. Modele przelozono na rzeczywiste elementy JSON Minecrafta z pikselowymi teksturami; jeden zlozony obrot ozdobnego krysztalu uproszczono do jednej osi, zgodnie z ograniczeniami formatu. Wnetrza sa puste, a widoczne nagrody pochodza z prawdziwego dropu danej pozycji.

**W wydaniu 0.4.0 nie podmieniano tych korpusow; w 0.5.0 mityczna celowo otrzymuje nowy korpus/wieko.** Testy porownuja 41 istniejacych assetow z wydaniem 0.3.1 bajt po bajcie — wszystkie sa niezmienione. Jedyna celowa podmiana starej geometrii to zamowiona nowa `inferno_skull.json`. Nowe modele zostaja obok starych: razem 7 typow / 23 definicje item_model.

### Mityczna — czytelniejsza, przestrzenna czaszka

Nowa czaszka ma schodkowo zaokraglona puszke czaszkowa, fizycznie wyciete oczodoly z zaglebionymi zarzacymi oczami, mostek i otwor nosowy, wystajace kosci policzkowe, szczeke, podbrodek oraz 8 gornych i 8 dolnych zebow. To nadal kanciasta czaszka Minecraft, nie fotorealistyczny model. Ognisty efekt, jego wznoszenie/wciaganie i poprawiony kierunek z 0.2.2 pozostaja bez zmian. Nowe tekstury maja osobne nazwy `_v040`; stare pliki tekstur nadal sa dostarczane.

**Migracja starego modelu:** przy pierwszym starcie 0.4.0 istniejacy `assets/mosaicchests/models/item/inferno_skull.json` zostanie zastapiony. Oryginal, rowniez recznie edytowany, trafi do `backup-skull-0.4.0-*/`. Znacznik `.visual-v040-skull-applied` zapobiega ponownej podmianie przy kolejnym starcie. Przy nowej instalacji, gdy model jest juz aktualny, nie powstaje zbedny backup. Nie kasuj znacznika bez swiadomego przywracania modelu. Migracja nie zmienia pozycji skrzyn, dropow, wag, kluczy ani `key-secret.txt`.

### Wgranie i pierwsze uzycie

1. Zrob backup i normalnie wylacz serwer Paper 1.21.4 / Java 21.
2. Zastap stary JAR przez **MosaicChests-0.4.0.jar**, bez pozostawiania dwoch JAR-ow. Zachowaj **caly folder MosaicChests**, pozycje, configs, crates, categories, `key-secret.txt` i znaczniki poprzednich migracji.
3. **MosaicItems 0.5.0 pozostaje bez zmian**, nadal dwa oddzielne pluginy i jedna wspolna paczka.
4. Po uruchomieniu zaczekaj na eksport modeli i zakonczenie startowego budowania, nastepnie wykonaj **`/mi texturepack`** i zaakceptuj nowa paczke klientem. **Tym razem przebudowa paczki jest wymagana** — doszly nowe JSON-y/PNG i zmienila sie czaszka.
5. Stare skrzynie pozostaja na swoich pozycjach. Nowe postawisz osobno, np.:

```text
/mch place astralna astral_spawn
/mch place glebinowa glebie_spawn
/mch place sloneczna slonce_spawn
/mch editdrop astral_spawn
/mch givekey TwojNick astral_spawn 1
/mch givekeyall astral_spawn 1
```

Kategorie maja wlasne szablony `categories/astralna.yml`, `glebinowa.yml`, `sloneczna.yml`; pliki `crates/<nazwa>.yml` kazdej pozycji sa niezalezne. Swieze skrzynie domyslnie nie maja nagrod — najpierw wypelnij edytor i ustaw wagi. LPM nadal pokazuje GUI z dropem i przyciskami **z animacja / bez animacji**. PPM z pasujacym fizycznym kluczem pozostaje szybkim otwarciem. Zasady zuzycia jednego klucza, jednej nagrody i bezpiecznego przerwania ruletki nie zmienily sie.

### Sprawdzenie 0.4.0

Dwa finalne czyste przebiegi po **319 testow**, bez porazek/bledow/pominiec. Nowe testy sprawdzaja zachowanie starych assetow, dodanie modeli bez resetu ustawien, limity elementow/obrotow Minecrafta, puste wnetrza, kierunek wieka i nieruchomy zawias, rozmiar paczki, anatomie geometrii czaszki i jednorazowa migracje z backupem. Wspolna paczka zostala zbudowana offline przez rzeczywisty builder MosaicItems 0.5.0 i sprawdzona we wszystkich jego 8 profilach. To nie stanowi deklaracji kompatybilnosci pluginu z klientami innymi niz 1.21.4.

W `PODGLAD/modele-0.4.0.html` jest samodzielny podglad **rzeczywistych JSON-ow i tekstur** z tej wersji: wszystkie 7 skrzyn i nowa czaszka. Sprawdzono go w WebGL bez bledow i bez zapytan do internetu. **Nie wykonano live-testu Paper/Minecraft** — podglad WWW ma inne oswietlenie niz klient gry. Na kopii serwera sprawdz nowe modele, stare pozycje, kierunek zawiasu/czaszki, efekty mitycznej, oba tryby otwierania oraz swoja ochrone regionow.

---

## Historia 0.3.1 — dwa przyciski w GUI po LPM

1. Kliknij skrzynie **LPM**, aby otworzyc podglad dropu i szans (za darmo, bez zuzywania klucza).
2. W dolnym rzedzie kliknij **lewym przyciskiem myszy** jeden z dwoch przyciskow:
   - slot 47 (48. pole GUI): **OTWORZ Z ANIMACJA** — losowanie i zwalniajaca ruletka CS;
   - slot 51 (52. pole GUI): **OTWORZ BEZ ANIMACJI** — od razu jedna nagroda i zamkniecie podgladu, bez okna/schedulera ruletki.
3. W obu trybach trzymaj pasujacy fizyczny klucz w glownej rece. Brak klucza, pelny ekwipunek albo wylaczona skrzynia nie zuzywaja klucza. Szanse i liczba nagrod sa identyczne w obu trybach.

PPM bezposrednio na skrzynie nadal jest skrotem do otwarcia z animacja (lub natychmiastowego, gdy administrator wylaczyl `roulette.enabled`). Nie dodano skrotu Shift+PPM. W GUI dziala zwykly LPM; shift, PPM, numery hotbara i przeciaganie nie uruchamiaja przyciskow otwarcia.

Klikniecie przycisku wykonuje sie w nastepnym ticku, poza obsluga InventoryClickEvent. Zduplikowane klikniecia przed wykonaniem sa pomijane; zamkniecie/zastapienie GUI lub wyjscie anuluja oczekujaca akcje bez zuzycia klucza. Przed otwarciem ponownie sprawdzane sa uprawnienie `mosaicchests.open`, zycie gracza, aktualna encja skrzyni, dystans do 6 blokow i linia widocznosci, a takze aktualny config/drop/klucz. Nie mozna otworzyc skrzyni z zachowanego GUI po odejsciu, jej usunieciu albo unloadzie.

Przy globalnym `roulette.enabled: false` przycisk animowany informuje o wylaczeniu, a przycisk natychmiastowy nadal dziala. To ustawienie nie jest potrzebne do indywidualnego wyboru trybu przez gracza.

**Aktualizacja:** wylacz serwer i zastap stary JAR przez **MosaicChests-0.3.1.jar**; zachowaj caly folder MosaicChests, szczegolnie `key-secret.txt`, `crates/`, pozycje i znaczniki migracji. MosaicItems **0.5.0** bez zmian. Nowe teksty dopisza sie do messages.yml. Paczka dzialajaca z 0.3.0/0.2.2 pozostaje taka sama — nie trzeba jej przebudowywac. Dwa pluginy, jedna paczka.

Weryfikacja: dwa czyste przebiegi po **292 testy** bez bledow, w tym 18 nowych testow przyciskow, trybu instant, deduplikacji i ponownej walidacji. Mocki GUI/API to nie dzialajacy serwer Paper — **brak live-testu klienta Minecraft**. Na kopii serwera sprawdz oba przyciski, oba rodzaje otwarcia, ESC przed kolejnym tickiem, spam klikniec, brak klucza, pelny ekwipunek, utrate uprawnien i odejscie od skrzyni. Wspolna paczka sprawdzona oddzielnie offline przez builder MosaicItems 0.5.0.

---

## Historia 0.3.0 — LPM podglad, PPM klucz i ruletka

- **LPM na skrzynie** otwiera darmowy podglad: do 45 pozycji w ich slotach, prawdziwe przedmioty (kopie metadanych), szansa procentowa oraz waga. Dziala rowniez z kluczem w rece. Waga zero jest oznaczona jako nieaktywna. Wylaczona skrzynia nadal udostepnia podglad.
- **PPM z pasujacym fizycznym kluczem w glownej rece** zuzywa jeden klucz i otwiera poziomy pasek 9 przedmiotow. Pasek zwalnia i zatrzymuje wygrana pod srodkowym znacznikiem. Domyslnie 100 tickow losowania + 20 tickow wyniku (5 + 1 s przy 20 TPS).
- Zwykly przedmiot o takiej samej nazwie ani klucz innej pozycji nie wystarcza. Bez klucza pojawia sie instrukcja, nie podglad.
- Szansa to `waga / suma dodatnich wag * 100%`: 100/100/50 daje 40/40/20. Liczby sa zaokraglone do czterech miejsc; bardzo mala dodatnia szansa jest pokazana jako <0.0001%. Wygrana jest losowana raz, zgodnie z wagami. Pozostale elementy tasmy sa jedynie dekoracja, a nie kolejnymi probami wygranej.
- **Rozliczenie jest natychmiastowe:** przed otwarciem GUI plugin sprawdza miejsce na kazda mozliwa nagrode, losuje wynik i wymienia klucz na nagrode. Nie odklada gotowego planu ekwipunku do konca animacji. Przedmiot jest juz w ekwipunku podczas przesuwania paska; komunikat pojawia sie na koncu lub przy wczesnym zamknieciu.
- Zamkniecie, wyjscie gracza i normalne wylaczenie pluginu koncza tylko prezentacje. Nie ma zwrotu klucza, ponownego losowania ani drugiej wyplaty. Podczas animacji kolejny start jest blokowany. Twarda awaria procesu/hosta nadal podlega zasadom zapisu danych gracza Minecrafta — to nie jest trwaly dziennik transakcyjny odporny na crash.
- Wszystkie klikniecia przenoszace przedmioty i przeciaganie w podgladzie/ruletce sa blokowane, lacznie z dolnym ekwipunkiem, shift, hotbarem, offhandem i creative. Kopii GUI nie da sie pobrac standardowymi interakcjami.
- Uprawnienia: `mosaicchests.preview` (LPM) oraz `mosaicchests.open` (PPM), domyslnie true. Admin i dotychczasowe komendy pozostaja bez zmian. Podglad wymaga zywego gracza, zasiegu i widocznosci. Paper oznacza nieatakowalne Interaction jako anulowane jeszcze przed eventem; obsluga LPM uwzglednia to wylacznie dla podgladu, nigdy wyplaty. W regionach blokujacych nawet odczyt sprawdz integracje z ochrona — samo anulowanie ataku nie odroznia sie tu od stanu poczatkowego Paper.

### Aktualizacja do 0.3.0

1. Zrob backup i normalnie wylacz serwer. Wymien stary JAR na `MosaicChests-0.3.0.jar` (nie zostawiaj dwoch JAR-ow).
2. **Zachowaj caly folder MosaicChests**, w tym `crates/`, `categories/`, `decorations.json`, `key-secret.txt`, assety i znaczniki migracji. Nie musisz od nowa stawiac skrzyn ani wydawac kluczy.
3. Zostaw **MosaicItems 0.5.0 bez zmian**. Nadal dwa pluginy i jedna wspolna paczka. Assety JSON/PNG i `chests.yml` sa identyczne z 0.2.2; przy dzialajacej paczce 0.2.1/0.2.2 ta aktualizacja nie wymaga jej przebudowy. Przy brakujacej paczce po eksporcie wykonaj `/mi texturepack`.
4. Nowe wpisy `menus` w messages.yml i `roulette` w config.yml dopisza sie automatycznie, bez nadpisywania Twoich ustawien. Ustawienia ruletki sa czytane przy starcie — po ich zmianie zrestartuj serwer.

```yaml
roulette:
  enabled: true
  duration-ticks: 100      # 40..300
  result-hold-ticks: 20   # 0..100
  sound: true
```

`enabled: false` wylacza tylko prezentacje — klucz nadal daje jedna prawidlowo losowana nagrode od razu. LPM nadal pokazuje drop. Nie zmieniono animacji skrzyn przy podejsciu ani poprawek kierunku/interpolacji z 0.2.2.

### Weryfikacja 0.3.0

Dwa finalne czyste przebiegi po **274 testy**, w tym nowe testy osi czasu, procentow, blokad klikniec, precancelled Interaction, wyplaty przy wlaczonej ruletce, zamkniecia/wyjscia/shutdown i bledu schedulera. Testy GUI i eventow korzystaja z mockow, nie dzialajacego Paper. Oddzielnie zweryfikowano offline wspolna paczke przez rzeczywisty builder MosaicItems 0.5.0. **Nie wykonano live-testu Minecraft/Paper** — na kopii serwera sprawdz ponizsze:

- LPM bez klucza i z kluczem: pelny drop i poprawne procenty, stan kluczy bez zmian.
- PPM pustej reki/zlego klucza: bez wyplaty; dobry klucz: minus jeden, jedna nagroda.
- Ruletka zwalnia, konczy sie w srodku na przedmiocie przyznanym w ekwipunku.
- ESC, wyjscie w polowie i normalny restart: brak drugiej nagrody i zwrotu klucza.
- Pelny ekwipunek: odmowa przed zuzyciem klucza; sprobuj tez z ostatnim kluczem zwalniajacym slot.
- Shift, cyfra, F, Q, double-click, przeciaganie i creative: brak wyciagania kopii.
- Sprawdz swoj plugin ochrony regionow oraz orientacje i stabilnosc modeli na kliencie 1.21.4.

---

## Historia: poprawka 0.2.2 — strona otwierania, czaszka i stabilne wieko


### Co poprawiono

- Wspolny uklad kierunkow korpusu, wieka, nagrod i ognistej czaszki. Zatrzask jest przodem, a zawias z tylu; wieko unosi przednia krawedz i odchyla sie do tylu.
- Skorygowano dodatkowy obrot Y o 180 stopni wykonywany przez renderer ItemDisplay. Wczesniejsze testy geometrii nie symulowaly tego kroku klienta. Zachowanie renderera opisuje historia ItemDisplay 23w16a [1](https://minecraft.fandom.com/wiki/Display). Poprawka kompensuje obrot w prawej rotacji transformacji, zamiast recznie obracac same JSON-y lub os zawiasu.
- Czaszka korzysta z tego samego ukladu przodu co skrzynia; pozostaje jedynie jej zamierzone, delikatne odchylanie/bujanie, a nie odwracanie do tylu.
- Nie wysylamy powtornie identycznych transformacji nieruchomego wieka i nie zerujemy ciagle jego interpolacji. To usuwa zidentyfikowane zbedne restarty interpolacji podczas 3-sekundowego pelnego otwarcia.
- Wszystkie aktualizacje modelu/efektow korzystaja z rzeczywistego interwalu silnika, bez twardo wpisanego czasu 2 tickow. Zmiany znaku tego samego kwaternionu, +0/-0 i szum ponizej mikrometra nie powoduja kolejnego restartu.

### Jak wgrac poprawke

1. Backup i normalne wylaczenie serwera.
2. Usun poprzedni JAR MosaicChests, wgraj **MosaicChests-0.2.2.jar**.
3. **Nie usuwaj folderu MosaicChests**, configow, pozycji, dropow, sekretu kluczy ani znacznikow migracji.
4. Uruchom serwer. Istniejace pozycje zostana odtworzone z poprawiona transformacja; nie trzeba ich stawiac ponownie.

Ta poprawka nie zmienia JSON-ow/PNG, pozycji, zapisanych katow yaw, kluczy ani wag. Poprawiony przod modelu zmieni jego wizualny kierunek wzgledem blednego renderowania 0.2.1; nie jest to przeniesienie pozycji. Nie obracaj starych danych recznie w decorations.json.

Jezeli paczka z **0.2.1 juz dziala**, aktualizacja do 0.2.2 nie wymaga nowej paczki — naprawa jest w transformacjach wysylanych przez plugin. Przy przechodzeniu ze starszych wersji lub braku zasobow po eksporcie i koncu poczatkowego budowania wykonaj `/mi texturepack`. MosaicItems **0.5.0 pozostaje bez zmian**.

### Weryfikacja i granice potwierdzenia

Nowe testy symuluja dodatkowy obrot klienta i sprawdzaja kierunek przodu dla roznych yaw, nieruchomy tylny zawias w calej animacji, wspolny kierunek czaszki/korpusu, poprawny porzadek skalowania/obrotow oraz brak ponawiania metadanych podczas nieruchomego otwarcia. Dwa koncowe przebiegi: po **234 testy**, bez bledow.

**Nie przeprowadzono live-testu klienta Minecraft.** Potwierdzono obliczenia i wywolania API na mockach, nie obraz ani zachowanie pakietow w Twoim kliencie. Jesli nadal widac drzenie, sprawdz na kopii serwera z klientem 1.21.4 i podaj, czy drga sam korpus/wieko czy tylko ogien/czaszka. Ruch ognia, nagrod i subtelne bujanie czaszki sa zamierzone; cale wieko w fazie pelnego otwarcia ma pozostawac nieruchome przy wylaczonym bob-height i obrocie typu.

## Nowosci 0.2.1 — pioruny, prawdziwy podglad dropu i ognista czaszka

### Pioruny i puste wnetrza

Epicka, legendarna i mityczna maja wystajace **pioruny na czterech naroznikach**, w kolorach danego modelu. Nie jest to nowa niebieska kategoria i nie sa to strzaly-przedmioty. Korpus zachowuje poprzednie proporcje, ale pioruny poszerzaja obrys z ok. 1.5 do ok. **2.06 bloku** przed obrotem.

Usunieto stale sztabki/krysztaly ze wszystkich czterech modeli srodka. **Brak aktywnego dropu = puste wnetrze.** Po dodaniu nagrod przez `/mch editdrop <nazwa>` wewnatrz pojawiaja sie miniaturowe kopie **rzeczywistych ItemStackow**, nie ogolne ikonki materialu. Zachowuja customowy model, teksture, komponenty i PDC, jesli klient ma wymagana paczke zasobow.

Domyslnie widac do **4 pierwszych aktywnych pozycji** z puli, uporzadkowanych po slocie edytora. Mozesz ustawic od 1 do 6. Pozostale nagrody **nadal normalnie biora udzial w losowaniu**, nawet jesli nie mieszcza sie w podgladzie. Rozmieszczenie podgladow nie jest wynikiem losowania i nie oznacza wygranej. Podglady lekko sie obracaja i sa chowane przy zamykaniu.

To encje **ItemDisplay**, nie wyrzucone przedmioty Item — nie da sie ich podniesc, nie zabieraja niczego z ekwipunku administratora i nie zuzywaja kluczy. Aktualizuja sie po zapisaniu edytora oraz mniej wiecej co 2 sekundy podczas otwarcia, np. po recznej zmianie wag. Waga 0 i `enabled: false` ukrywaja odpowiadajacy podglad. Nietypowo duzy, obcy model itemu moze wymagac wlasnego dopasowania geometrii/skali; nie konwertujemy dowolnych modeli innych pluginow.

### Cykl przy stojacym graczu

Otwieranie (domyslnie 1 s) → **3 s w pelni otwarta** → zamykanie (1 s) → **0.5 s zamknieta** → ponowne otwieranie. Petla trwa, dopoki uprawniony do aktywowania animacji gracz stoi w poblizu. To nadal odrebne od odbioru nagrody przez PPM i klucz. Podejscie nigdy samo nie losuje dropu.

Gdy wszyscy odejda poza promien zamkniecia, model od razu zaczyna zamykanie, bez czekania na koniec 3 s. Powrot w trakcie zamykania po odejsciu odwraca ruch plynnie. Histereza 5/5.25 nadal dziala rowniez podczas wymuszonego cyklu. Czasy sa w tickach; sekundy podano dla 20 TPS.

### Mityczna: ogien wystrzeliwuje i formuje czaszke

Podczas otwierania z wnetrza rosnie slup ognia, a nad nim formuje sie i unosi ognista, rogata czaszka. Podczas zamykania czaszka opada i zmniejsza sie do srodka, razem z chowajacym sie ogniem. Animacja powtarza sie przy kolejnych cyklach.

**Nie korzystamy z czasteczek.** Ogien i czaszka to dwa dodatkowe modele ItemDisplay; ogien ma animowana teksture PNG + `.mcmeta`. Wylaczenie czasteczek klienta nie powinno ich ukryc. Widocznosc nadal wymaga poprawnego zaladowania paczki, obslugi ItemDisplay i odpowiedniego zasiegu renderowania encji klienta. Nie da sie zagwarantowac widocznosci, jesli sam klient wylaczy renderowanie encji/modeli.

To efekt wizualny: bez prawdziwych blokow ognia, obrazen, pociskow, podpalania i fizycznego oswietlania otoczenia. Jasnosc modeli jest ustawiona na 15. Nie dodano dzwiekow.

### Konfiguracja

Nowe brakujace wpisy dopisza sie automatycznie do `chests.yml`:

```yaml
defaults:
  cycle:
    enabled: true
    hold-open-ticks: 60
    closed-pause-ticks: 10
  preview:
    enabled: true
    max-items: 4
```

Te same `cycle.*` i `preview.*` mozesz nadpisac wewnatrz wybranej definicji `chests.<typ>`. `cycle.enabled: false` przywraca poprzednie ciagle otwarcie, dopoki ktos stoi obok. `preview.enabled: false` wylacza miniatury nagrod. Limity: hold/pause 1..12000 tickow, max-items 1..6. Definicja `chests.mityczna` ma `inferno: true`; ustaw `false`, aby wylaczyc sam efekt ognistej czaszki. Po zmianie wygladu/tych parametrow uzyj `/mch texturepack`.

### Aktualizacja bez utraty dropu

Zrob backup i wylacz serwer, podmien tylko JAR na **0.3.1**, zachowaj folder MosaicChests, sekret kluczy i wszystkie `crates/*.yml`. Nowe pliki zasobow instaluja sie same. Jednorazowa migracja podmienia **7 standardowych modeli** (3 korpusy nowych skrzyn i 4 puste srodki), rowniez ich recznie edytowane wersje. Oryginaly trafiaja do `backup-details-0.2.1-*/`. Znacznik `.visual-v021-applied` zapobiega ponownej podmianie; nie kasuj go bez swiadomego przywracania backupu.

Migracja 0.2.1 **nie zmienia pozycji, dropu, wag ani sekretu/kluczy**. Po starcie poczekaj na eksport oraz koniec budowania i wykonaj `/mi texturepack`, aby klient pobral nowe modele. MosaicItems **0.5.0 pozostaje bez zmian**. Starsze migracje wygladu wciaz dzialaja przy przeskakiwaniu ze starszych wersji.

### Losowanie nie wybiera najwiekszej wagi

Mechanizm pozostaje losowy i niezalezny od animacji/podgladu. Wieksza waga tylko zwieksza prawdopodobienstwo; **nie gwarantuje** zwyciestwa. Przy `100,100,50` rzeczywiste szanse nadal wynosza `40%,40%,20%`. Test obejmuje tez sytuacje, w ktorej pozycja z waga `1` wygrywa z pozycja `1000`.

### Wydajnosc i weryfikacja nowych efektow

Podglady i dwa dodatkowe modele mitycznej istnieja tylko podczas otwierania, otwarcia i zamykania; po zamknieciu sa usuwane. Limit dotyczy kazdej aktywnej pozycji. Stawianie wielu mitycznych skrzyn blisko siebie zwieksza liczbe encji i ruch metadanych — zachowaj rozsadny limit serwera. Efekty sa usuwane przy usunieciu pozycji, reloadzie, wylaczeniu i unloadzie chunka.

Dodatkowe testy sprawdzaja dokladny czas petli, ponowne otwieranie bez odejscia, histereze, przerwanie po odejsciu, odwrocenie ruchu, rozne interwaly silnika, granice animacji ognia/czaszki, puste modele, geometrie piorunow, backup migracji i miniatury dropu bez ruszania ekwipunku.

Podglad opublikowany przy 0.2.1 przedstawia symulacje modeli oraz cyklu mitycznej (nie dolaczamy go ponownie do tej poprawki kodu). To **nie nagranie z Paper**, nie test pobrania paczki ani potwierdzenie dzialania cudzych modeli itemow. Podglad pokazuje pusta pule — rzeczywiste miniatury pojawia sie po dodaniu Twojego dropu na serwerze.

## Szybki przyklad

Patrz na podloze i postaw model legendarnej z nazwa `spawn`:

```text
/mch place legendarna spawn
/mch editdrop spawn
```

W edytorze kliknij przedmioty w swoim ekwipunku, aby dodac **kopie** nagrod do gornych 45 slotow. Klikniecie kopii u gory usuwa ja. Kliknij **ZAPISZ** (zielony barwnik w dolnym pasku). Zamkniecie bez zapisu lub przycisk ANULUJ odrzuca zmiany. Twoje rzeczy nie sa zabierane ani rozdawane przez edytor.

Po zapisie powstaje pula w `plugins/MosaicChests/crates/spawn.yml`. Zmien tam `weight` przy nagrodach — pola `item` pozostaw bez zmian. Wagi sa czytane przy otwieraniu, wiec nie trzeba przebudowywac paczki ani restartowac serwera.

Wydaj klucze:

```text
/mch givekey Nick spawn 5
/mch givekeyall spawn 1
```

Gracz trzyma pasujacy klucz **w glownej rece** i klika skrzynie **PPM**. Jedno udane otwarcie zuzywa jeden klucz i daje **jedna nagrode**, czyli jeden zapisany stos przedmiotu (np. 16 diamentow, jesli taki stos dodano do puli). Wynik trafia od razu do ekwipunku, a ruletka CS prezentuje go przez kilka sekund (szczegoly 0.3.0 wyzej).

## Stawianie i nazwy

```text
/mch place gold lucky_spawn
/mch place epicka epic_spawn
/mch place legendarna legend_spawn
/mch place mityczna mythic_spawn
```

`<typ>` wybiera wyglad/animacje. `[nazwa]` wybiera konkretna postawiona pozycje i jej drop. Dwie legendarne skrzynie `spawn` i `event` maja **oddzielne** pliki i klucze.

Bez podania nazwy plugin wybiera np. `legendarna`, potem `legendarna-2`, `legendarna-3`. Dozwolone sa male litery `a-z`, cyfry, `_` i `-`, od 1 do 40 znakow, bez spacji. Nazwy nie sa dzielone przez wszystkie pozycje jednego typu.

Przy stawianiu automatycznie tworzony jest `crates/<nazwa>.yml`, powiazany z UUID pozycji. Nie zmieniaj recznie pol `format`, `name`, `placement` ani nazwy pliku — to nie jest obslugiwana metoda przemianowania/przenoszenia skrzyni.

Po aktualizacji stare pozycje dostana wlasne configi i automatyczne nazwy bez zmiany polozenia. Sprawdz je przez `/mch list` oraz `/mch info <nazwa>`; lista pokazuje nazwe, UUID, typ, swiat i wspolrzedne.

## Kategorie gotowe od razu

```text
categories/gold.yml
categories/epicka.yml
categories/legendarna.yml
categories/mityczna.yml
```

To szablony dla **nowo stawianych pozycji**: domyslny wyglad nazwy klucza, lore, material i ustawienia dropu. Podczas stawiania szablon jest kopiowany do osobnego `crates/<nazwa>.yml`. Pozniejsze zmiany kategorii nie nadpisuja configow istniejacych pozycji.

Domyslne pule sa **puste dla bezpieczenstwa** — nie losujemy wymyslonych nagrod. Dodaj swoje przez edytor. Pusta pula lub same zerowe wagi oznaczaja brak mozliwosci odbioru nagrody i brak zuzycia klucza. Wlasne typy z `chests.yml` bez szablonu dostana podstawowy config pozycji.

## Jak dzialaja szanse

Ustalony sposob to **wagi**, nie niezalezne testy procentowe. Zawsze wybierana jest najwyzej jedna pozycja, a przy poprawnej niepustej puli i dostepnym miejscu dokladnie jedna.

Dla wag `100, 100, 50`:

- pierwsza nagroda: **40%**;
- druga nagroda: **40%**;
- trzecia nagroda: **20%**.

Nie mozna jednoczesnie zagwarantowac kilku nagrod na 100% i wydac tylko jednej. W tym systemie `100` oznacza wage 100, nie gwarancje otrzymania danej pozycji.

Przyklad **fragmentu**, ktory edytujesz w wygenerowanym pliku (nie usuwaj istniejacych pol `item`):

```yaml
drops:
  slot_01:
    weight: 100
    # item: pozostaw wygenerowana wartosc
  slot_02:
    weight: 100
    # item: pozostaw wygenerowana wartosc
  slot_03:
    weight: 50
    # item: pozostaw wygenerowana wartosc
```

Waga `0` wylacza dana pozycje z losowania. Wagi moga byc ulamkowe, np. `0.5`, i nie musza sumowac sie do 100. Zakres jednej wagi: `0..1000000000`. Wartosci ujemne, NaN, nieskonczonosc i tekst zamiast liczby sa bledem.

**Wazne dla edytora:** nowy lub zmieniony przedmiot w slocie dostaje wage `100`. Niezmieniony przedmiot w tym samym slocie zachowuje dotychczasowa wage. Sloty odpowiadaja kluczom `slot_01` do `slot_45`.

## Edytor dropu i przedmioty

- Maksymalnie 45 nagrod na jedna pozycje.
- Edytor dziala na kopiach: klikniecie w dolnym ekwipunku kopiuje caly klikniety stos do pierwszego pustego slotu u gory. Nie przeciagaj przedmiotow kursorem — przeciaganie i przekladanie sa celowo zablokowane.
- Klikniecie kopii u gory usuwa ja z przygotowywanej puli.
- ZAPISZ zatwierdza; zamkniecie/Escape/anulowanie nie zapisuje zmian.
- Jedna osoba moze edytowac dana pozycje naraz. Podczas edycji odbior nagrod z niej jest zablokowany.
- Jesli ktos zmieni plik w trakcie edycji, zapis zostanie odrzucony zamiast nadpisania zmian. Zamknij i otworz edytor ponownie.
- Rzeczy zapisuja sie przez pelna serializacje ItemStack Paper, z iloscia, nazwa, lore, enchantami, komponentami i PDC. Mozna dodawac wydane przedmioty MosaicItems. Nie odtwarzamy ich tylko z materialu/nazwy.
- Limit jednego zapisu przedmiotu to 32 KiB; limit pliku 2 MiB. Przedmioty o zbyt duzych danych lub stosy przekraczajace dopuszczalny rozmiar sa odrzucane.
- W configu nagrody sa zapisane jako `item: <Base64 danych Paper>`. Nie edytuj tego recznie — przedmiot zmien przez edytor.
- Ta wersja wydaje przedmioty, **nie wykonuje komend nagrod** ani nie dodaje waluty przez Vault.

## Klucze

```text
/mch givekey <nick> <nazwa> [ilosc]
/mch givekeyall <nazwa> [ilosc]
```

Ilosc domyslnie **1**, od **1 do 64** na komende. `givekey` wymaga gracza online. `givekeyall` **nie przyjmuje nicku** i wydaje klucze wszystkim aktualnie online; nie jest kolejka dla graczy offline. Gracze bez miejsca sa pomijani z komunikatem i podsumowaniem, bez wyrzucania kluczy na ziemie.

Klucz jest fizycznym przedmiotem, domyslnie `TRIPWIRE_HOOK`, z nazwa, lore i polyskiem. Wyglad tekstu/material mozna ustawic w `crates/<nazwa>.yml` w sekcji `key`. Nowe klucze uzywaja aktualnej konfiguracji; stare nadal pasuja po zmianie wygladu, bo autoryzacja nie zalezy od widocznej nazwy ani materialu.

Klucz ma identyfikator UUID konkretnej pozycji i podpis HMAC serwera. Samo przemianowanie zwyklego haczyka w kowadle nie tworzy klucza. Klucz do innej pozycji tego samego typu nie pasuje. To nie jest system zabezpieczajacy przed administratorem, kopiowaniem prawdziwych przedmiotow w creative ani pluginem majacym pelny dostep do serwera.

**Zachowuj `key-secret.txt` i `.key-secret-initialized` w backupie.** Sekret nie jest zasobem klienta i nie jest dolaczany do paczki. Jego utrata sprawi, ze podpisy starych kluczy nie beda mogly byc sprawdzone. Plugin odmowi cichego odtworzenia juz zainicjalizowanego, brakujacego sekretu.

## Otwieranie i zabezpieczenia

- PPM w niewidoczny obszar interakcji modelu, pasujacy klucz w glownej rece.
- Wymagane `mosaicchests.open`, domyslnie dostepne wszystkim. Spectator nie odbiera nagrod.
- Sprawdzana jest aktywna pozycja, `enabled`, pasujacy podpis klucza, niepusta pula, bliskosc i linia widzenia. Anulowane przez inny plugin zdarzenie interakcji nie jest obslugiwane. Nie jest to pelna integracja wszystkich systemow regionow.
- Odbior ma ograniczenie czestotliwosci ok. 0.75 s na gracza i pomija druga reke.
- Przed losowaniem sprawdzane jest miejsce na **kazda mozliwa nagrode** po odjeciu jednego klucza. Przy braku miejsca nie tracisz klucza. Sprawdzamy cala pule, aby nie dalo sie odrzucac niechcianych wynikow zapchanym ekwipunkiem.
- Zuzycie jednego klucza i dodanie jednej nagrody sa planowane na kopii calego ekwipunku magazynowego i stosowane razem na glownym watku. Nie wyrzucamy resztek nagrod na ziemie. Ostatni klucz moze zwolnic slot na wygrana.
- Uszkodzony zapis nagrody nie powoduje zuzycia klucza. Zerowa waga nie bierze udzialu w losowaniu.
- Zdarzenia przenoszenia/wyjmowania kopii z edytora sa anulowane, w tym shift, numery, wyrzucanie, creative middle-click, zbieranie double-clickiem i drag. Klikniecia dodajace kopie sa obslugiwane osobno.

Wyplata jest natychmiastowa; animacja modelu nadal reaguje na podejscie, niezaleznie od posiadania klucza. Samo podejscie nie losuje i nie zuzywa kluczy. Skrzynia nie znika po wygranej.

Po sukcesie `openings.log` dostaje wpis z czasem, UUID gracza, nazwa/UUID pozycji, ID nagrody i liczba sztuk. To dziennik audytowy, nie transakcyjna baza ani dowod niezawodnosci przy twardym przerwaniu procesu/awarii dysku. Inwentarz gracza jest zapisywany zwyklym mechanizmem Paper. Rotuj/archiwizuj rosnacy log. Nie gwarantujemy atomowosci miedzy plikami gracza, konfiguracji i logiem w chwili naglej awarii systemu.

## Komendy i uprawnienia

Administrator: `mosaicchests.admin`, domyslnie OP. Gracz: `mosaicchests.open`, domyslnie true. Alias pelny `/mosaicchests`.

```text
/mch help
/mch list
/mch place <gold|epicka|legendarna|mityczna> [nazwa]
/mch info [nazwa|UUID]
/mch remove [nazwa|UUID]
/mch editdrop <nazwa>
/mch givekey <nick> <nazwa> [ilosc]
/mch givekeyall <nazwa> [ilosc]
/mch texturepack
/mch reload
/mch pack [gracz|all]
```

`info`/`remove` bez nazwy/UUID wskazuja najblizsza pozycje w promieniu 8 blokow, nie obiekt pod celownikiem. Konsola wymaga nazwy/UUID.

**Usuniecie pozycji zachowuje jej config** jako archiwum. Nie mozna juz otwierac tej pozycji ani wydawac do niej kluczy. Nazwa pozostaje zarezerwowana, dopoki administrator swiadomie nie przeniesie pliku poza `crates/`. Nowa pozycja ma nowy UUID, wiec stare klucze nie zaczna pasowac tylko przez ponowne uzycie nazwy.

## Instalacja / aktualizacja z 0.1.x

1. Backup calego folderu MosaicChests, MosaicItems, swiata i danych graczy. Wylacz serwer.
2. Podmien **tylko JAR MosaicChests** na 0.3.1, usuwajac poprzedni JAR. Zachowaj dotychczasowe foldery i konfiguracje. MosaicItems **0.5.0** zostaje bez zmian.
3. Uruchom serwer normalnie (bez Bukkit `/reload` przy podmianie JAR-a).
4. Plugin utworzy `categories/`, `crates/`, sekret i configi dla starych pozycji. Domyslnie bez nagrod, aby nie wydawac czegos przypadkowego.
5. Poczekaj na eksport modeli i zakonczenie poczatkowego budowania MosaicItems, potem `/mi texturepack` i zaakceptuj paczke.
6. `/mch list`, potem `/mch editdrop <nazwa>`, ZAPISZ, ustaw wagi i wydaj klucze.

Nie trzeba ponownie stawiac starych modeli. Jesli przeskakujesz ze starszych wydań, wciaz dzialaja poprzednie jednorazowe migracje wygladu 0.1.2/0.1.3, z backupami `backup-visual-0.1.2-*` oraz `backup-details-0.1.3-*`. Ich znaczniki `.visual-v012-applied` i `.visual-v013-applied` pozostaja wazne; nie kasuj ich. Migracja 0.1.2 ustawia wymiary gold i koryguje wysokosc, a 0.1.3 podmienia dwa standardowe modele luckyblocka z backupem oryginalow. Zrob wlasny backup przed aktualizacja.

Przed cofaniem do wersji czysto dekoracyjnej zrob pelny backup i wylacz serwer. Starszy JAR nie obsluguje nowych kluczy/dropu. Nie lacz przypadkowych zapisow pozycji i konfiguracji z roznych backupow.

## Modele, paczka i pliki

- `gold`: zloty luckyblock z pytajnikami, obrot calego modelu, pionowo unoszona pokrywa. Zamkniety 1.5 x 1.5 x 1.5, dolna krawedz 0.25 nad podlozem; otwarty model wysoki na 2 bloki. Rzut obracanego kwadratu na osie swiata moze byc szerszy.
- `epicka`: fioletowe panele, perlowe okucia i rozowe krysztaly.
- `legendarna`: zloto, bursztyn, korona i sztabki.
- `mityczna`: ciemny metal, czerwone pekniecia, rogi, demoniczna maska.
- Trzy nowe skrzynie maja odchylane wieka (domyslnie 82 stopnie), bez obrotu calego korpusu. Wszystkie aktywuja animacje po podejsciu ok. 5 blokow, teraz z petla opisana wyzej; odejscie wszystkich poza 5.25 przerywa petle i zamyka model.

`chests.yml` definiuje wyglad i animacje **typow**, natomiast `crates/<nazwa>.yml` — drop i klucz konkretnej pozycji. `decorations.json` zawiera wspolrzedne. `messages.yml` pozostaje edytowalny. Stare wlasne tresci wiadomosci sa zachowywane, nowe klucze dopisywane.

Baza pozycji to trzy niepersistujace ItemDisplay (jeden srodek jest teraz niewidoczny) i jedna niepersistujaca encja Interaction; dodatkowo powstaja ograniczone miniatury dropu i dwa modele efektu mitycznej podczas otwarcia. Brak fizycznego bloku, kolizji czy prawdziwego ekwipunku kontenera; obszar Interaction sluzy tylko do klikniecia. Modele odtwarzaja sie w zaladowanych chunkach, bez wymuszania ich ladowania. Restart/unload resetuje faze animacji, nie pozycje.

Tryb `pack.mode: auto` przy dzialajacym MosaicItems eksportuje modele do `MosaicItems/contents/mosaicchests_bridge/`; tylko MosaicItems wysyla wspolna paczke. MosaicChests nie uruchamia wtedy HTTP ani drugiej paczki. Port **8124 nie jest potrzebny**. Nie edytuj zarzadzanego eksportu recznie.

Po edycji modeli lub definicji wygladu `/mch texturepack` odczytuje pliki, eksportuje i zleca przebudowe/wysylke MosaicItems. Jesli MosaicItems jest zajety, poczekaj i ponow `/mi texturepack`. Samo `/mi texturepack` uzywa juz wyeksportowanych modeli. Edycja wag/dropu nie wymaga paczki.

Bez MosaicItems `auto` przechodzi w samodzielna paczke; mozna wymusic `pack.mode: standalone`. Wtedy wymagany jest poprawny publiczny URL i osiagalny osobny port HTTP (domyslnie 8124). Ustawienia techniczne `config.yml` wymagaja restartu. Nie dodano konwersji dekoracji na starszych klientow; ViaVersion nie gwarantuje renderowania.

## Weryfikacja i ograniczenia

Dwa koncowe przebiegi `clean verify`: po **274 testy**, bez porazek, bledow i pominiec. Obejmuja poprzednie modele/animacje/paczki, pliki indywidualnych skrzyn, wagi (w tym 100/100/50), podpisy kluczy, restart, walidacje, ochrone sciezek, zachowanie wag w edytorze, guardy zdarzen GUI oraz planowanie i zastosowanie wymiany klucz/nagroda, pelny ekwipunek i rollback wyjatku.

**Testy GUI, ekwipunku i otwierania korzystaja z mockow Bukkit, nie z uruchomionego Paper.** Serializacja ItemStack jest wywolywana przez API Paper; nie przeprowadzono rzeczywistego round-trip wszystkich obcych itemow na serwerze. Testy nie dowodza braku kazdego mozliwego dupe'a ani zgodnosci ze wszystkimi pluginami.

Oddzielna kontrola offline generatora MosaicItems 0.5.0 potwierdza wszystkie 14 definicji item_model, modele i tekstury w 8 profilach wspolnego ZIP-a, razem z oryginalnymi zasobami MosaicItems. Nie oznacza to kompatybilnego renderowania na wszystkich tych klientach.

**Nie wykonano live-testu Paper/klienta Minecraft.** Najpierw sprawdz na kopii serwera: PPM, klucze, zapis po restarcie, pelny ekwipunek, disconnect podczas edycji, wlasne przedmioty i pluginy regionow. Logi testow w `CHECKS/`. Podglady modeli sa symulacja wygladu, nie potwierdzeniem dzialania dropu ani renderowania efektu w grze.
