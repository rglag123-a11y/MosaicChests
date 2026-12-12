# MosaicChests

**Wersja 0.5.2 · Paper 1.21.4 · Java 21**

Osobny plugin skrzyn, modeli, kluczy, pul nagrod i animacji. Zachowano zatwierdzone modele i konfiguracje wydania 0.5.2.

### Wspolna paczka z MosaicItems

MosaicChests i MosaicItems to **dwa osobne projekty oraz dwa osobne JAR-y**. Mostek do MosaicItems pozostaje zachowany. Aktualny przygotowany obok projekt MosaicItems ma wersje **0.5.2**; wspolny build z nim byl sprawdzony offline. Starsze fragmenty dokumentacji Chests przywoluja MosaicItems 0.5.0 jako wersje uzywana podczas tamtego wydania — nie sa poleceniem cofniecia aktualnego projektu.

Szczegoly konfiguracji i ograniczen: [README_PL.md](README_PL.md).

Do repozytorium trafiaja tylko domyslne zasoby, nie dane dzialajacego serwera. Zachowaj prywatnie serwerowe klucze, dane nagrod/graczy i `key-secret.txt`. Nie usuwaj ich z istniejacej instalacji przy aktualizacji JAR-a.

## Budowanie

Wymagania: **JDK 21**, **Maven 3.9+**, internet z dostepem do Maven Central i repozytorium Paper.

```sh
mvn clean verify
```

Gotowy plugin znajdziesz w `target/MosaicChests-0.5.2.jar`. Maven pobierze zaleznosci samodzielnie. Ich JAR-ow nie dodawaj do repozytorium. Na Linuksie/CI ustaw lokalizacje obslugujaca nazwy plikow UTF-8, np. `LANG=C.UTF-8`.

## Co jest w repozytorium

- `pom.xml` — konfiguracja kompilacji;
- `src/main/java/` — kod pluginu;
- `src/main/resources/` — domyslne konfiguracje, `plugin.yml` i wymagane zasoby;
- `src/test/` — testy i ich fixture; **nie usuwaj ich zasobow**;
- `.gitignore` — pomija buildy, dane serwera i typowe lokalne sekrety;
- `.gitattributes` — zasady plikow tekstowych i binarnych;
- `LICENSE.txt` — zachowana licencja projektu.

Nie ma tu `.git`, historii commitow, gotowych JAR-ow, serwera ani prywatnych konfiguracji dzialajacego serwera. Utworz wlasne repozytorium i pierwszy commit. **JAR-y oraz ZIP-y wydaniowe dodawaj jako zalaczniki w GitHub Releases**, nie jako kolejne kopie katalogu projektu.

Przed publikacja przejrzyj pliki. `.gitignore` nie usuwa sekretu, ktory ktos juz dodal do historii Git. Nie publikuj danych graczy, hasel, tokenow ani serwerowego `key-secret.txt`.

## Stan i testy

Punkt wyjscia to zrodla wydania **0.5.2**. Przy porzadkowaniu folderu zachowano bajt w bajt `pom.xml`, caly `src/` i pozostale pliki projektu poza zastapieniem lokalnego `.gitignore`, o ile wystepowal. Dodano dokumentacje repozytorium i `.gitattributes`; nie zmieniano logiki pluginu.

Wczesniejsze testy wydania: **424 testow w kazdym z dwoch przebiegow**, bez bledow. Nie wykonano ich ponownie w ramach przygotowania tych folderow. Teraz sprawdzono integralnosc kopiowania i strukture repozytoriow, nie nowa kompilacje ani dzialanie na zywym serwerze.

Szczegolowe dokumenty wydaniowe moga odwolywac sie do logow `CHECKS/` lub podgladow z pelnego ZIP-a wydania — celowo nie dolaczono ich do tego czystego repozytorium.

## Publikacja

W GitHub Desktop utworz nowe repozytorium w osobnym pustym miejscu. Nastepnie skopiuj **zawartosc tego folderu** do folderu utworzonego przez Desktop, sprawdz zmiany, wykonaj Commit i wybierz Publish repository. `pom.xml` oraz `src/` maja byc na glownym poziomie repozytorium, bez dodatkowego `source/`.

Autor pluginu: **przek0nanie_**. Nie dodano polaczenia z kontem GitHub, sekretow ani automatycznej publikacji.
