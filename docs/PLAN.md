# Plan projektu: Expense Tracker

Aktualizuj ten plik po każdym skończonym zadaniu (`[ ]` → `[x]`).
Zaczynając sesję z agentem: *"Przeczytaj AGENTS.md i docs/PLAN.md, zajmiemy się: <punkt z listy>"*.

## Model danych
- **User**: id, email (unikalny), passwordHash, createdAt
- **Category**: id, name, user (właściciel)
- **Expense**: id, amount (BigDecimal), description, date, category, user, createdAt

Relacje: User 1—N Category, User 1—N Expense, Category 1—N Expense.

## Endpointy REST (`/api`)
| Metoda | Ścieżka | Opis |
|---|---|---|
| POST | /auth/register | rejestracja |
| POST | /auth/login | logowanie, zwraca JWT |
| GET | /users/me | dane zalogowanego użytkownika (id z tokena) |
| GET | /categories | lista kategorii użytkownika |
| POST | /categories | dodanie kategorii |
| PUT | /categories/{id} | edycja |
| DELETE | /categories/{id} | usunięcie |
| GET | /expenses | lista z filtrami: `from`, `to`, `categoryId`, `uncategorized`, `minAmount`, `maxAmount`, `sort`, `page`, `size` |
| POST | /expenses | dodanie wydatku |
| PUT | /expenses/{id} | edycja |
| DELETE | /expenses/{id} | usunięcie |
| GET | /stats/summary | `from`, `to` (domyślnie ostatnie 12 miesięcy): suma, liczba, wydatki wg kategorii i wg miesięcy |

## Ekrany frontendu
- `/login`, `/register`
- `/dashboard`: karty z sumami (ten miesiąc, poprzedni), wykres kołowy wg kategorii, wykres słupkowy wg miesięcy
- `/expenses`: tabela z filtrami i sortowaniem, przyciski dodaj/edytuj/usuń (modal z formularzem)
- `/categories`: zarządzanie kategoriami

## Etapy

### Etap 0: Setup
- [x] Repo + `git init`, `.gitignore`, `CLAUDE.md`, ten plik
- [x] `docker-compose.yml` z PostgreSQL
- [x] Szkielet Spring Boot (Web, JPA, Security, Validation, PostgreSQL driver) + połączenie z bazą, H2 do testów
- [x] Szkielet React (Vite) + Tailwind + React Router (Tailwind później zastąpiony CSS Modules)
- [x] Zmienne środowiskowe w `.env` (poza repo), wzór w `.env.example`

### Etap 1: Autoryzacja
- [x] Encja User, repozytorium
- [x] Rejestracja (hashowanie hasła BCrypt, walidacja)
- [x] Logowanie + generowanie JWT
- [x] Weryfikacja JWT (wbudowany filtr resource server: `JwtDecoder` + `oauth2ResourceServer` w `SecurityConfig`)
- [x] Testy serwisu auth
- [x] Frontend: strony login/register, kontekst auth, chronione trasy

### Etap 2: Kategorie i wydatki (CRUD)
- [x] Encje Category i Expense, DTO, mappery
- [x] CRUD kategorii (tylko własne)
- [x] CRUD wydatków (tylko własne, walidacja kwoty i daty)
- [x] Globalna obsługa błędów (`@RestControllerAdvice`)
- [x] Testy serwisów
- [x] Frontend: przejście z Tailwinda na CSS Modules
- [x] Frontend: strona kategorii
- [x] Frontend: strona wydatków (lista + formularz dodawania/edycji)

### Etap 3: Filtrowanie i statystyki
- [x] Filtrowanie, sortowanie i paginacja wydatków (backend)
- [x] Frontend: panel filtrów i paginacja
- [x] Endpoint `/stats/summary`
- [x] Frontend: dashboard z wykresami (Recharts)

### Etap 4: Dopracowanie
- [x] Przegląd stanów ładowania/błędów/pustych list + drobne poprawki (język komunikatów walidacji, leniwe ładowanie dashboardu)
- [x] README: opis, screenshoty, instrukcja uruchomienia, stack

## Pomysły na później (opcjonalne)
- Dockerfile dla backendu i frontendu, pełny `docker compose up` (pominięte w Etapie 4: baza już działa w Dockerze,
  a uruchomienie backendu i frontendu to dwie komendy z README)
- Seed z przykładowymi danymi do demo (pominięte: dane do screenshotów z tymczasowego skryptu, kilka wydatków
  łatwo dodać ręcznie)
- Wdrożenie, np. Render / Railway / Fly.io (pominięte: README ze screenshotami pokazuje aplikację)
- Eksport wydatków do CSV
- Budżety miesięczne z ostrzeżeniem o przekroczeniu
- Wydatki cykliczne
- Ciemny motyw

## Notatki / decyzje
- (tu wpisuj ustalenia, np. dlaczego wybrano JWT w pamięci zamiast localStorage)
- Spring Boot 4 (nie 3): aktualna wersja, 3.x nie ma już darmowego wsparcia. Java 17 (minimum dla Boot 4).
- Backend czyta `../.env` przez `spring.config.import=optional:file:../.env[.properties]` (wbudowane w Springa,
  bez dodatkowej biblioteki). Zmienne środowiskowe systemu mają pierwszeństwo przed `.env`.
- Testy używają H2 w pamięci (`src/test/resources/application.properties`), więc nie potrzebują Dockera.
  Uwaga: H2 to nie Postgres, więc bardziej złożone zapytania (np. statystyki) trzeba sprawdzić też na Postgresie.
- Schemat bazy na razie przez `ddl-auto=update`; migracje (np. Flyway) rozważyć później.
- Style: CSS Modules zamiast Tailwinda (decyzja z Etapu 2, przed stronami CRUD): style w osobnych plikach,
  więcej swobody i porządku niż długie listy klas w JSX. Vite zmienia nazwy klas na unikalne, więc `.title`
  w dwóch modułach się nie gryzie. Zmienne CSS (kolory itd.) i reset przeglądarki w `index.css`.
  Wspólne elementy: `Button` (`variant`: primary/secondary), `ErrorAlert`. Marginesy ustawia rodzic przez `className`.
- Frontend woła backend przez względne `/api/...`; w trybie dev proxy Vite przekazuje to na `localhost:8080`,
  więc na razie nie potrzebujemy konfiguracji CORS w Springu.
- Tabela użytkowników to `users`, bo `user` to słowo zarezerwowane w PostgreSQL.
- Bez Lomboka: gettery/settery w encjach piszemy ręcznie (zasada „bez nowych bibliotek bez pytania”).
- Email normalizowany: `trim()` w `RegisterRequest` (przed walidacją `@Email`), małe litery w `AuthService`.
- Hasło: 8–72 znaki (72 bajty to limit BCrypta). Rejestracja nie zwraca tokena, token daje dopiero `/login`.
- `SecurityConfig` na razie minimalny: CSRF wyłączony, sesje STATELESS, otwarte `/api/auth/**` i `/error`.
- JWT przez `spring-boot-starter-security-oauth2-resource-server` (oficjalny moduł Springa), a nie jjwt:
  bez własnego filtra, a `jjwt-jackson` używa Jacksona 2, podczas gdy Boot 4 ma Jacksona 3.
- Token: HS256, klucz `JWT_SECRET` z `.env` (Base64, min. 32 bajty), `sub` = id użytkownika, ważność `jwt.expiration` (domyślnie 1h).
  Bez refresh tokenów: po wygaśnięciu trzeba zalogować się ponownie.
- Logowanie: nieznany email i złe hasło dają ten sam błąd 401, żeby nie zdradzać, które konta istnieją.
- Brak/zły/przeterminowany token: 401 (a nie 403). Id zalogowanego użytkownika zawsze z tokena (`jwt.getSubject()`),
  nigdy z URL-a. W Etapie 2 wydzielić do tego wspólny helper dla kontrolerów.
- `SecurityIntegrationTest` (MockMvc + H2) pilnuje, że chronione endpointy wymagają poprawnego tokena.
- Limit hasła BCrypta to 72 **bajty**, nie znaki (np. „ą” = 2 bajty). Sprawdzane osobno w `RegisterRequest`
  (`@AssertTrue`) i w `validation.js`; bez tego 40 × „ą” dawało 500.
- Frontend: interfejs po angielsku. Token tylko w pamięci (`api/client.js` + `AuthProvider`), więc F5 wylogowuje.
  Na później: refresh token w ciasteczku `httpOnly`, żeby sesja przetrwała odświeżenie.
- Po rejestracji automatyczne logowanie. Przekierowania robią `GuestRoute`/`ProtectedRoute` (powrót na stronę z `state.from`).
- Odpowiedź 401 na żądanie z tokenem (np. wygasły token) → interceptor axios wylogowuje.
- `/.well-known/oauth-protected-resource`: publiczny opis API (RFC 9728) dodawany domyślnie przez Spring Security 7, bez poufnych danych.
- Relacje tylko `@ManyToOne(fetch = LAZY)` (jednokierunkowe): `User` nie ma list kategorii/wydatków, pobieramy je przez repozytoria.
- Mappery bez MapStruct: statyczne `XxxResponse.from(encja)`. `ExpenseResponse.from()` czyta leniwą kategorię,
  więc wywołujemy go tylko w metodach `@Transactional` serwisu (`open-in-view=false`).
- Kategoria wydatku opcjonalna (`null` = „Uncategorized”). Usunięcie kategorii ustawia `category = null`
  w jej wydatkach (`ExpenseRepository.clearCategory`, jeden `UPDATE`), nic nie jest kasowane kaskadowo.
- Nazwa kategorii unikalna w obrębie użytkownika (`UNIQUE(user_id, name)`), maks. 50 znaków, `trim()` w `CategoryRequest`.
- Wydatek: kwota `numeric(12,2)` + `@Positive @Digits(10, 2)`, data `@PastOrPresent` (bez przyszłych),
  opis opcjonalny (maks. 255, pusty → `null`). Kolumna daty to `expense_date`, bo `DATE` to słowo kluczowe SQL.
- Id zalogowanego użytkownika w kontrolerach: `@CurrentUserId Long userId` (meta-adnotacja na `@AuthenticationPrincipal`
  z wyrażeniem SpEL zamieniającym `sub` z tokena na `Long`).
- Cudzy zasób → 404 (jak nieistniejący), nie 403, żeby nie zdradzać, że istnieje. Repozytoria zawsze filtrują po `userId`.
- Duplikat nazwy kategorii sprawdzany bez względu na wielkość liter (w serwisie) → 409. Ograniczenie `UNIQUE` w bazie
  rozróżnia wielkość liter, więc przy równoczesnych żądaniach teoretycznie mogą powstać „Food” i „food”.
- Integracyjne testy na H2 dzielą jedną bazę (wspólny kontekst Springa), więc używają unikalnych emaili (UUID).
- `categoryId` z treści żądania wydatku sprawdzany przez `findByIdAndUserId`: cudza/nieistniejąca kategoria → 404
  (ten sam `CategoryNotFoundException`). Bez tego dałoby się podpiąć wydatek pod cudzą kategorię.
- `PUT /expenses/{id}` podmienia wszystkie pola; `categoryId = null` odpina kategorię.
- Lista wydatków: `@EntityGraph(attributePaths = "category")`, żeby kategorie przyszły w jednym zapytaniu (JOIN),
  a nie osobnym SELECT-em na każdy wydatek (problem N+1). Na razie pełna lista od najnowszych; paginacja w Etapie 3.
- Błędy API w formacie `ProblemDetail` (RFC 9457, `application/problem+json`): `type`, `title`, `status`, `detail`, `instance`;
  przy walidacji dodatkowo `errors: {pole: komunikat}`. `GlobalExceptionHandler` dziedziczy po `ResponseEntityExceptionHandler`
  (obsługuje błędy samego Springa: zły JSON, zły typ w URL-u, 405...). Własne wyjątki dziedziczą po `NotFoundException` (404)
  albo `ConflictException` (409). Nieoczekiwany wyjątek → 500 z ogólnym komunikatem, szczegóły tylko w logach.
- 401 przy braku/złym tokenie zwraca filtr Spring Security (pusta treść + nagłówek `WWW-Authenticate`, standard OAuth2),
  a nie `@RestControllerAdvice`. Na razie zostawiamy; ewentualnie później własny `AuthenticationEntryPoint` z `ProblemDetail`.
- Strony zalogowanego użytkownika w `AppLayout` (górny pasek: nawigacja `NavLink`, email, Log out), trasa zagnieżdżona
  pod `ProtectedRoute`.
- Dane z API przez własne hooki (`useCategories`): stan `{ data, loading, error }`, flaga `ignore` w `useEffect` przeciw
  spóźnionym odpowiedziom, `reload()` przez licznik `reloadKey`. Po dodaniu/edycji/usunięciu lista aktualizowana lokalnie
  z odpowiedzi serwera (bez ponownego pobierania całości).
- Kategorie: edycja w wierszu (Enter zapisuje, Escape anuluje), usuwanie z `window.confirm`. 404 przy edycji/usuwaniu
  (kategoria usunięta gdzie indziej) → komunikat na stronie i odświeżenie listy.
- Wspólne style pól: `FormField.module.css`; inny komponent importuje ten moduł i łączy klasy w JSX
  (`${fieldStyles.input} ${styles.input}`). Nie używamy `composes ... from` między plikami: Vite wypisuje wtedy
  ostrzeżenie PostCSS przy każdym buildzie. `FormField` przyjmuje `children` wyświetlane obok pola (np. przycisk „Add”).
- Wydatki: tabela + modal na natywnym `<dialog>` (`showModal()`: tło, Escape, fokus w oknie). O otwarciu/zamknięciu
  decyduje tylko stan Reacta: `cancel` (Escape) ma `preventDefault()`, a spóźnione zdarzenie `close` jest ignorowane,
  jeśli dialog został w międzyczasie otwarty ponownie (inaczej szybkie kliknięcie po zamknięciu gubiło modal).
- Kwota w formularzu jako tekst z `inputMode="decimal"` (przyjmuje „12,50” i „12.50”), wysyłana jako liczba.
  Waluta: stała `CURRENCY = 'PLN'` w `utils/format.js`, formatowanie `Intl` wg języka przeglądarki („12,50 zł”).
- Daty jako `"YYYY-MM-DD"`; „dziś” liczone z lokalnej daty (nie `toISOString()`, które jest w UTC).
- Błędy 400 z backendu (`errors` w `ProblemDetail`) trafiają pod pola formularza (`getFieldErrors`).
- Na telefonie tabela wydatków przewija się w bok we własnym kontenerze (kolumna kwoty jest wtedy poza ekranem;
  do rozważenia widok kart na wąskich ekranach).
- `GET /expenses`: parametry zbiera rekord `ExpenseFilter` (wiązany z URL-a, `@Valid`). Wszystkie filtry opcjonalne,
  zakresy dat i kwot włącznie. `uncategorized=true` = wydatki bez kategorii (nie razem z `categoryId`).
  Złe wartości → 400 z mapą `errors`; wartość nie do sparsowania (np. `from=abc`) → `"invalid value"` zamiast
  technicznego komunikatu Springa. Uwaga: wtedy Spring nie tworzy rekordu, więc pozostałe reguły (np. `size`)
  zgłosi dopiero kolejne żądanie. Błędy zakresów mają klucze `dateRangeValid`, `amountRangeValid`, `categoryFilterValid`.
- Filtry jako Specifications (wbudowane w Spring Data JPA, `ExpenseSpecifications`): serwis składa tylko podane warunki
  przez `Specification.allOf`, `ownedBy(userId)` zawsze. Zamiast `@Query` z `(:x IS NULL OR ...)`, które na Postgresie
  ma problemy z typem parametrów `null`. `findAll(spec, pageable)` nadpisane w repozytorium tylko po to, żeby dodać `@EntityGraph`.
- Sortowanie `sort=date|amount,asc|desc` (domyślnie `date,desc`), biała lista przez `@Pattern`: dowolne pole
  (np. `user.passwordHash`) pozwalałoby zgadywać dane po kolejności wyników. Zawsze dodatkowe sortowanie po `date`/`id`,
  żeby kolejność była stabilna między stronami.
- Paginacja: `page` od 0, `size` domyślnie 20, maks. 100. Odpowiedź to własny `PageResponse`
  (`content`, `page`, `size`, `totalElements`, `totalPages`), a nie springowy `Page`. Strona za końcem = pusta lista.
- Indeks `idx_expenses_user_date (user_id, expense_date)` pod najczęstsze zapytanie (tworzony przez `ddl-auto=update`).
- `JpaSpecificationExecutor` dodaje `delete(DeleteSpecification)`, więc w testach `delete(any())` jest niejednoznaczne:
  trzeba pisać `any(Expense.class)`.
- Lista wydatków: filtry, sortowanie i strona w URL-u (`useSearchParams`, hook `useExpenseQuery`), np.
  `/expenses?from=2026-11-01&categoryId=5&sort=amount,asc&page=2`. Wstecz cofa zmianę, link da się skopiować,
  a dashboard może linkować do przefiltrowanej listy. Domyślne wartości nie trafiają do URL-a. Złe wartości
  (np. `?page=abc`, `from=2026-02-31`, odwrócony zakres) są pomijane w `parseExpenseQuery`, więc backend nie dostaje 400.
  Strona w URL-u i na ekranie od 1, w API od 0 (przeliczenie tylko w `toApiParams`).
- Filtry stosowane po „Apply”/Enter (szkic w stanie `ExpenseFilters`, a nie zapytanie przy każdym znaku). Panel dostaje
  `key` z zastosowanych filtrów, więc po zmianie z zewnątrz (Wstecz, „Clear filters”) React tworzy go od nowa.
  Sortowanie nagłówkami Date/Amount (`aria-sort`) działa od razu; zmiana filtrów lub sortowania → strona 1.
- Wydatki (inaczej niż kategorie): po dodaniu/edycji/usunięciu ponownie pobieramy bieżącą stronę zamiast poprawiać
  listę lokalnie, bo przy filtrach i stronach nowy wydatek może nie pasować albo należeć na inną stronę.
  Strona za końcem (np. po usunięciu jedynego wydatku na ostatniej) → przejście na ostatnią z `replace`.
- `useExpenses`: zamiast flagi `loading` pamiętamy klucz żądania, do którego należy ostatni wynik
  (`loading = result.key !== requestKey`). Efekt nie ustawia stanu synchronicznie (reguła lintera hooków),
  a stara strona zostaje widoczna (przygaszona) podczas ładowania kolejnej.
- `getErrorMessage`: „Can't reach the server” tylko dla prawdziwego błędu sieci (`axios.isAxiosError` bez `response`).
  Wyjątek spoza axiosa (błąd w naszym kodzie) → ogólny komunikat + `console.error` (raz na błąd, `WeakSet`).
  Błędów axiosa nie logujemy: mają w sobie konfigurację żądania z nagłówkiem `Authorization` (token).
- `GET /stats/summary`: jedna odpowiedź na cały dashboard: `from`, `to`, `total`, `count`, `byCategory`
  (`{category: {id, name} | null, total, count}`, od największej sumy, przy remisie A–Z, „Uncategorized” na końcu)
  i `byMonth` (`{month: "2026-11", total, count}`, każdy miesiąc okresu, puste jako 0, uzupełniane w serwisie).
  Domyślnie od 1. dnia miesiąca 11 miesięcy wstecz do dziś. Karty „ten/poprzedni miesiąc” = dwa ostatnie `byMonth`.
- Statystyki liczy baza: dwa zapytania JPQL z `SUM`/`COUNT`/`GROUP BY`, wyniki od razu w małe rekordy
  (`SELECT new ...CategoryTotalRow(...)`), serwis zamienia je na DTO. Po kategorii `LEFT JOIN e.category`
  (inaczej wydatki bez kategorii by zniknęły). Po miesiącu `year()`/`month()` z HQL (działa na H2 i Postgresie,
  `date_trunc` tylko na Postgresie). Sprawdzone ręcznie na PostgreSQL. `total`/`count` = suma grup po kategorii.
- Okres walidowany w `StatsService` po uzupełnieniu domyślnych dat (nie adnotacjami): odwrócony albo dłuższy niż
  10 lat → `InvalidPeriodException` (baza `BadRequestException`) → 400 z `detail`.
- „Dziś” z beana `Clock` (`ClockConfig`) zamiast `LocalDate.now()`: test jednostkowy podaje `Clock.fixed(...)`.
  Strefa serwera; dashboard wysyła `from`/`to` policzone z lokalnej daty przeglądarki.
- Java 17: bez `List.getFirst()`/`getLast()` (są od Javy 21).
- Dashboard: okres w URL-u (`/dashboard?period=6m`, presety 6m / 12m / year, domyślnie 12m bez parametru).
  `from`/`to` liczone z lokalnej daty przeglądarki (`utils/statsPeriod.js`), zawsze pełne miesiące do dziś.
  `useStatsSummary` ma ten sam wzorzec klucza żądania co `useExpenses` (stare dane przygaszone przy zmianie okresu).
- Kafelki: suma za okres, ten miesiąc (ze zmianą % wobec poprzedniego, bez procentu gdy poprzedni = 0)
  i poprzedni miesiąc (= dwa ostatnie `byMonth`; w styczniu przy „This year” go nie ma). Zmiana procentowa
  bez czerwieni/zieleni: wyższe wydatki nie zawsze są „złe”.
- Wykres miesięcy: Recharts `BarChart` z propem `responsive` (rozmiar z CSS Modules, bez stylów inline),
  jedna seria = jeden kolor, bez legendy. Kolory jako zmienne CSS (`--color-chart-*` w `index.css`), bo atrybuty
  SVG `fill`/`stroke` przyjmują `var(...)`. Dla czytników ekranu `aria-label` na wykresie i ukryta tabela z danymi.
- Kategorie: lista poziomych pasków w HTML + małe SVG (szerokość `rect` w % jako atrybut), nie wykres Recharts,
  bo każdy wiersz to link do `/expenses?categoryId=…&from=…&to=…` (z `toSearchParams`), a linki działają
  z klawiatury. Pasek = udział w sumie okresu. Bez wykresu kołowego (długości porównuje się łatwiej niż kąty).
- Dashboard ładowany leniwie (`React.lazy` w `App.jsx`, `Suspense` wokół `<Outlet />` w `AppLayout`): Recharts
  trafia do osobnego pliku (~357 kB), główna paczka ~348 kB zamiast ~700 kB (znikło ostrzeżenie Vite > 500 kB).
- Komunikaty walidacji zawsze po angielsku: `spring.web.locale=en` + `spring.web.locale-resolver=fixed`. Domyślnie
  Spring brał język z nagłówka `Accept-Language` (albo z języka systemu serwera), więc polska przeglądarka dostawała
  „nie może być odstępem” obok naszych angielskich komunikatów. Test w `CategoryIntegrationTest` wysyła `pl-PL`.
- README celowo krótkie (opis, funkcje, stack, uruchomienie, 2 screenshoty), po angielsku. Bez tabeli API
  i struktury katalogów (jest tutaj i na GitHubie). Screenshoty (`docs/screenshots/`) z tymczasowego konta demo
  z wygenerowanymi danymi, usuniętego po zrobieniu zdjęć. Usunięty szablonowy `frontend/README.md` z Vite.
