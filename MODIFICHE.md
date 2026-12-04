# Registro delle modifiche — VolleyballScouting

> Documento vivo: elenca e argomenta tutte le modifiche apportate al progetto durante
> l'integrazione del front-end e la messa in funzione dell'applicazione.
> Viene aggiornato man mano che il lavoro procede.

**Ultimo aggiornamento:** 26/11/2026
**Contesto:** branch `provaDBMS` (commit `c244521`; `master` contiene il backend fino a `59d1447`) e `front-end_try`. Obiettivo: rendere l'applicazione
avviabile e navigabile (database, pagine, bottoni), correggendo gli errori che impedivano compilazione,
avvio e login, realizzando i template Thymeleaf e impostando l'architettura dei ruoli.

> **Nota (26/08/2026):** dopo un rollback, rifattorizzati data-layer e sicurezza: id delle
> entità in `UUID` (`GenerationType.UUID` in `BaseModel`), autenticazione via `AppUserDetails`
> risolto da `AppUserDetailsService`, ruoli convertiti con `PlayerRole.valueOf(...)`.

> **Nota (14/09/2026):** a valle del ricevimento col professore, revisione del **domain model**
> (Gaphor) e delle scelte progettuali (sezione 10): Address embeddable, owner Coach + `mappedBy`,
> metodi `assign`, entità `Admin`, rinomina `Set`→`GameSet`, fix getter `Performance`, pulizia
> `security/a`, fix `birthdate` nel seeder.

> **Nota (05/10/2026):** consolidata l'**architettura "Soluzione A"** (separazione Admin/Coach,
> sezione 11), irrobustite le guardie nei controller, rifatto `players/form.html`, esteso il
> `DataSeeder` e configurato `.gitignore`. Dopo un **merge** e un successivo **revert** del merge
> `provaDBMS`, lo stato è stato verificato: nessun conflitto residuo, refactor intatto, codice
> coerente. La **gerarchia `ROLE_ADMIN > ROLE_COACH` è stata rimossa di proposito** (vedi 11).
> Il blocco "gestione partite" è stato tolto dal revert e va rifatto (sezione 12). Nella stessa
> giornata sono state fissate alcune **convenzioni di progettazione** trasversali (sezione 13).

> **Nota (21/10/2026):** avviato il **prototipo di design dell'area Coach** (sezione 14): mockup
> HTML cliccabile e **separato dal codice**, con dati finti ma permessi reali, per definire il
> design dell'applicazione da presentare al professore prima di scriverlo nei template Thymeleaf.

> **Nota (22/10/2026):** **deciso il disegno del modulo partite + scouting** (sezione 12 riscritta):
> l'admin crea partita e set in anticipo, il coach scouta solo la propria squadra accumulando i
> contatori lato interfaccia e a "Fine set" crea in blocco le `Performance` del set; i punteggi
> restano all'admin e non influiscono sulle statistiche. **Nessun cambio di schema.** Evoluto anche
> il prototipo (sezione 14): ruolo Ospite + consultazione pubblica, statistiche con grafici a torta
> dei 5 fondamentali, accenti arancioni stile Mikasa.

> **Nota (25/10/2026):** introdotto il **ruolo Arbitro** (`Referee`, sezione 12.7) e l'interfaccia
> **`Account`** condivisa da Admin/Coach/Player/Referee (13.13); `UserAccountService` con la cascata
> Admin → Coach → **Referee** → Player (13.5). `MatchFormDTO` porta **id** invece di entità;
> `MatchService.save` ora applica le **regole di sovrapposizione** per arbitro e squadre (13.9) e
> `MatchWebController` è nel repo con `new`/`create` (12.4). Nuove convenzioni: **controllo di
> appartenenza nel service** (13.8, applicato), **gruppi di validazione** (13.10, applicato), **binding di
> date/ore** (13.11, applicato), **eccezioni di dominio → errore nel form** (13.12). **Attenzione:** il
> disegno 12.2/12.3 (set creati dall'admin, punteggi all'admin) va **riallineato** col ruolo Arbitro (12.7).
>
> **Verifiche del codice pushato (25/10, sera) — due passaggi:**
> 1. `940d4ea` ("Merge branch 'provaDBMS' into front-end_try") su `origin/front-end_try`: trovati 2 errori
>    bloccanti e diversi punti da allineare.
> 2. **`df2ec96` ("MatchController and Player edits") su `origin/provaDBMS`**: applicati controllo di
>    appartenenza, unicità username in modifica, `OnCreate/OnUpdate extends Default`, finestra di
>    sovrapposizione, `MatchWebController`. **Restano i 2 errori bloccanti**, ora con una sola variante
>    nuova: vedi **sezione 9.3**.
>
> *(Correzione:* una prima versione di questa nota diceva che `provaDBMS` fosse ancora ad `a033588`: era un
> riferimento remoto non aggiornato in locale, il branch era già a `df2ec96`.)*

> **Nota (08/11/2026):** il **backend di Match, Team e Coach è chiuso** e la gestione degli errori è unificata
> (`ResourceNotFoundException`, `BusinessRuleException`, `GlobalExceptionHandler`; errori globali nei form,
> popup previsto lato frontend). Le partite non si modificano: si **ricreano**; la ricerca usa le
> **Specifications**. Il frontend passa a un compagno di gruppo: i nomi degli attributi del model e gli URL sono
> il contratto fra i due (**sezione 15.1**). **Tutta la sezione 15 prevale sulle precedenti** dove c'è contrasto.
> Restano da correggere tre slash finali negli URL, `deleteMatch` e i file `DB.*` tracciati (15.10).

> **Nota (14/11/2026):** chiusi i controller dell'**arbitro**: gestione degli account da parte dell'admin
> (`RefereeWebController`) e conduzione della partita (`MatchPlayWebController`: avvio entro un'ora dall'orario,
> chiusura dei set con il punteggio finale, set vinti ricalcolati). Le pagine di dettaglio ricevono **DTO** che
> contengono solo i dati che chi guarda può vedere; `PerformanceService` lavora con gli UUID. Restano tre punti
> da correggere in `4d88a79` (sicurezza degli arbitri, dettaglio squadra non collegato, `PerformanceService`) e la
> **decisione sulla squadra nella `Performance`** prima dello scouting. Vedi **sezione 16**, che prevale dove
> c'è contrasto.

> **Nota (17/11/2026):** **scouting del coach completato** lato backend: pagina con la rosa e invio del
> "Fine set" una sola volta per squadra e per set; la **squadra viene salvata in ogni `Performance`** (le
> statistiche non seguono più i trasferimenti); `Performance` è immutabile. Il dettaglio partita usa un DTO con il
> flag `canScout` (punto d'ingresso dello scouting). **Decisioni:** set chiusi e statistiche inviate sono
> definitivi (nessuna correzione, nemmeno dall'admin); le statistiche si vedono **solo a fine partita**.
> `pom.xml` su Spring Boot 3.5.16 e Java 25. Prossimo: cambio password, test, dati dimostrativi. Vedi
> **sezione 17**, che prevale dove c'è contrasto.

> **Nota (19/11/2026):** **backend completo nelle funzioni**: aggiunto il **cambio password** per tutti i ruoli
> (`AccountWebController`, `UserAccountService.changePassword`), verificate le ultime correzioni, tolti i file
> `DB.*`, unito `provaDBMS` in `master`. Decisa l'impostazione dei **test** (subito per model, service e query;
> controller dopo il frontend) e dell'integrazione con il branch del frontend. Vedi **sezione 18**.

> **Nota (26/11/2026):** **iniziata la scrittura dei test del backend.** Scritti i test del **model** (`GameSetTest`,
> `MatchTest`, classe di supporto `TestData`) e trovato, grazie a loro, un bug in `Match.closeCurrentSet` (i punti
> rifiutati restavano nel set; ora vengono ripristinati). Decisa la strategia per i **service** (Mockito per le regole,
> `@DataJpaTest` per le query, `@SpringBootTest` solo per l'avvio) e iniziato `PerformanceServiceTest`. Chiarito il flusso
> di invio dello scouting (binding automatico di Spring). **Non verificato su GitHub**: nessun push con i test.
> Vedi **sezione 19**.

> **Nota (26/11/2026) — registri unificati:** questo file **unisce** le due copie di `MODIFICHE.md` che erano
> divergenti: quella del **backend** (Project/`provaDBMS`, aggiornata a oggi) e quella di **`front-end_try`** (424
> righe, ferma al **22/10**, commit `ecd7c33`). La copia del frontend era un sottoinsieme più vecchio: tutto ciò che
> conteneva è già qui, superato dalle sezioni successive (set creati dall'admin e punteggi all'admin in 12.2/12.3,
> rotte `score`/`sets` all'ADMIN in 3.4, `MatchService.save` non compilabile, "niente lambda" in 13.6, controllo
> duplicato di proposito in 13.4). Le sole informazioni che mancavano sono state riportate: il **secondo coach
> demo** che la copia del frontend dà per presente su `front-end_try` (sezione 4) e la nota sugli **spazi nelle
> `@Query` concatenate** (13.2). **D'ora in poi c'è un solo registro:** questa versione sostituisce `MODIFICHE.md`
> su `front-end_try` (o lo si toglie da lì), e resta la copia viva nel Project. *(Fatto il 26/11 dalla chat
> frontend: il file su `front-end_try` è stato sostituito con questa versione.)*

> **Nota (26/11/2026) — frontend:** iniziati i **template veri** su `front-end_try`, una pagina alla volta col design
> del prototipo: nuovo `style.css`, `layout.html` con navbar per ruolo e messaggi flash, `matches/list.html`,
> `matches/form.html`; nel `DataSeeder` arbitro e secondo coach in blocchi indipendenti. Vedi
> **sezione 20**.

---

## 1. Correzioni che impedivano la COMPILAZIONE

### 1.1 `model/Player.java` — metodo `setPassword`
- **Prima:** `public String setPassword(...)` con tipo di ritorno ma senza `return` → `missing return statement`.
- **Dopo:** `public void setPassword(...)`. Un setter non restituisce valori.

---

## 2. Correzioni che impedivano l'AVVIO

### 2.1 `model/Match.java` — collezione dei set senza annotazione
- **Prima:** `private List<Set> sets` senza annotazione JPA → `MappingException`.
- **Dopo:** `@OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)`.
- **Perché:** uno-a-molti con lato proprietario `GameSet` (`@ManyToOne @JoinColumn("match_id")`);
  `cascade`/`orphanRemoval` riflettono la composizione.

### 2.2 `VolleyballScoutingApplication.java` — rotta duplicata su `/`
Classe main `@RestController` con `@GetMapping("/")` → `Ambiguous mapping`. Ripulita: solo
`@SpringBootApplication` + `main`.

### 2.3 (Operativo) Classi compilate obsolete in `target/`
`ClassNotFoundException` da vecchie classi → risolto con `./mvnw clean`.

---

## 3. Correzioni LOGICHE / di configurazione

### 3.1 `pom.xml` — versione di Thymeleaf
Rimossa la `<version>` forzata `2.1.8.RELEASE`; aggiunta `thymeleaf-extras-springsecurity6`.

### 3.2 `model/Coach.java` — `getPassword()` restituiva stringa vuota
Da `return "";` (BCrypt non autenticava mai) a `return password;` + `setPassword(String)`.

### 3.3 `dto/PlayerFormDto.java` — validazione ruolo e data
`@NotBlank` su enum → `@NotNull`; `@DateTimeFormat` su `birthdate`.

### 3.4 `config/SecurityConfig.java` — regole di accesso (stato al commit `a033588`, invariato fino a `df2ec96`)
> **Aggiornato l'08/11/2026:** URL dei dettagli in stile `/entità/{id}/details`, regole per i coach, `**` solo in coda. Vedi **15.5 e 15.6**.

- **Pubbliche:** `/`, `/login`, `/home`, risorse statiche; in sola lettura (GET) `/teams`,
  `/teams/list`, `/teams/details/**`, `/players/list`, `/players/details/**`, `/players/free`,
  `/matches`, `/matches/list`, `/matches/details/**`.
- **ADMIN:** `/admin/**`; partite `/matches/new`, `/matches/create`, `/matches/*/edit`,
  `/matches/*/update`; **console H2** `/h2-console/**`.
- **COACH:** `/players/new`, `/players/create`, `/players/*/edit`, `/players/*/update`;
  `/teams/new`, `/teams/create`, `/teams/*/edit`, `/teams/*/update`; `/matches/*/scout/**`.
- **REFEREE (nuovo):** `/matches/*/play`, `/matches/*/score/**`, `/matches/*/sets/**`, `/referee/**`.
  (`score` e `sets` erano dell'ADMIN: **passano all'arbitro**, vedi 12.7.)
- `anyRequest().authenticated()`; `defaultSuccessUrl("/home", true)`; `frameOptions(sameOrigin)` e
  `csrf.ignoringRequestMatchers("/h2-console/**")`.
- **Nessuna gerarchia dei ruoli** (rimossa di proposito, vedi 11).
- **Attenzione all'ordine:** in Spring Security vince la **prima** regola che corrisponde. Le regole
  `ADMIN` su `/matches/new`, `/create`, `/*/edit`, `/*/update` devono stare **sopra** le GET pubbliche
  più larghe (es. `GET /matches/**`), altrimenti il form di creazione sarebbe visibile a tutti. Test
  rapido: aprire `/matches/new` da non autenticati → deve dare login o 403.
- *Pulizia ancora da fare:* import inutilizzati (`RoleHierarchy`, `RoleHierarchyImpl`, `model.Admin`), campo
  `userDetailService` non usato, `//TODO: URL MAPPING PER REFEREE` ormai obsoleto e un commento
  fuorviante sopra `/h2-console` ("ripristinato a permitAll").
- **Mancano ancora** i `permitAll` per `/coaches/new` e `/coaches/register` (vedi 10.9).

### 3.5 `controller/PlayerWebController.java` e `service/PlayerService.java`
- Redirect corretti (`/players/list`, `/players/details/{id}`); `formAction` e `roles` nelle liste.
- **Guardia anti-NPE (05/10):** se `coachService.getCoachTeam(...)` è `null`, l'errore viene esposto
  come errore globale via `BindingResult` invece di una `NullPointerException` su `t.getId()`.
- **Controllo di appartenenza (falla trovata e corretta, 25/10) — APPLICATO in `df2ec96`.** Prima
  `/players/{id}/edit` e `/update` richiedevano il ruolo COACH ma **non verificavano che il giocatore fosse
  della squadra del coach**: bastava cambiare l'UUID nell'URL. Ora: `PlayerService.findOwnedBy(playerId,
  teamId)` lancia `AccessDeniedException` (→ 403) se il giocatore non è di quella squadra;
  `updatePlayer(UUID teamId, UUID playerId, PlayerFormDTO form)` lo chiama come prima riga;
  `showEditForm` ed `editPlayer` risolvono la squadra del coach dal principal (`teamId` è `null` se il coach
  non ha squadra → anche allora 403). Vedi 13.8.
- **Username in modifica — APPLICATO:** nel service, dopo `findOwnedBy`, il cambio è ammesso solo se
  `!p.getUsername().equalsIgnoreCase(form.username()) && isUsernameTaken(...)` è falso; nel controller un
  `try/catch` su `IllegalArgumentException` con `br.rejectValue("username", ...)`.
- **Da rifinire (verifica `df2ec96`):**
  - `findOwnedBy` è annotato `@Transactional` (lettura-scrittura) ma è una **lettura**: toglierlo, eredita
    `readOnly = true` dalla classe;
  - il `catch` del controller attribuisce **qualsiasi** `IllegalArgumentException` al campo `username`: anche
    `findById` ("Giocatore specificato non trovato", id inesistente nell'URL) finirebbe sotto lo username.
    È il caso concreto che motiva la `BusinessRuleException` (13.12);
  - il pre-check `isNumberAlreadyTaken` resta nel controller (errore sul campo): scelta voluta (13.4).
- **Pre-check nel controller (decisione 25/10):** restano quelli già presenti (username, numero) perché
  danno l'errore **sul campo**; **non** si aggiunge gestione della concorrenza (un solo coach per squadra
  → rischio trascurabile).
- **Rifiniture suggerite (non applicate):** `@RequestParam PlayerRole role` al posto di
  `String` + `PlayerRole.valueOf(...)` (un valore errato oggi dà 500; Spring converte la stringa vuota in
  `null`); la cascata di `if` in `listPlayers` ignora le combinazioni di filtri → una `PlayerSpecifications`;
  `findByTeamIdAndNumber` → `Optional<Player>`.
- **Già corretto (storico):** il controller iniettava `CoachRepository`/`PlayerRepository` per il controllo di
  username duplicato; ora usa `UserAccountService` (13.3/13.5), anche in `PlayerService.save`; import dei
  repository rimossi dal controller in `df2ec96`.

### 3.6 `controller/TeamWebController.java`
- `editTeam` → `/teams/details/{id}`; `formAction`.
- **Vincolo 1:1 e iniezione (05/10):** iniettato `CoachService`, corretta l'invocazione da statica a
  d'istanza; se il coach ha già una squadra → redirect al dettaglio (e in `create` errore dedicato).

### 3.7 Collegamento Coach↔Team alla creazione squadra — **APPLICATO**
`TeamService.save(TeamFormDto, UUID coachId)` carica il coach gestito e imposta `coach.setTeam(saved)`;
il controller usa `@AuthenticationPrincipal AppUserDetails` e passa `userDetails.getId()`.

### 3.8 `application.properties` — `spring.jpa.open-in-view=true` — **APPLICATO**

---

## 4. NUOVI file Java / configurazione
- `controller/HomeController.java` — `GET /`, `/login`, `/home`.
- `controller/MatchWebController.java` — **nel repo dal commit `f930962`** (vedi 12.4).
- `model/Admin.java` + `repository/AdminRepository.java` (vedi 10.7).
- `model/Referee.java` + `repository/RefereeRepository.java` + `service/RefereeService.java` +
  `dto/RefereeFormDTO.java` (vedi 12.7).
- `Account` — interfaccia comune ai quattro tipi di utente (vedi 13.13). **Nel repo è in
  `config/Account.java`** (package `config`), non in `model`: le entità del dominio importano da `config`,
  una dipendenza al contrario rispetto a un'architettura a strati. **Da spostare in `model/`.**
- `service/UserAccountService.java` + `dto/UserAccount` (record) — vedi 13.5.
- `repository/AddressRepository.java` — **rimosso** (Address embeddable).
- `config/DataSeeder.java` — solo sviluppo/test: admin da properties, un coach demo con squadra e 2
  giocatori. Demo: `coach`/`coach123`, giocatori `player123`, admin `admin`/`admin123`.
  - **Il "secondo coach demo" (serie C Polisportiva Remo Masi, Rufina) annunciato il 05/10 NON è nel codice
    del repo:** probabilmente perso col revert. Ripristinarlo o togliere la menzione.
    *Dall'unione dei registri (26/11):* la copia di `MODIFICHE.md` su `front-end_try` lo registra come aggiunto il
    05/10 "per testare scenari a due squadre": potrebbe quindi esistere ancora su quel branch. Verificare con
    `git grep -n "Remo Masi" origin/front-end_try` e, se c'è, riportarlo nel `DataSeeder` all'integrazione (utile
    anche per i dati dimostrativi di 18.5).
  - **ERRORE DI COMPILAZIONE (presente in `df2ec96`; RISOLTO in `ce3d620`/`cff3aa1`, vedi 15.8):** `new Referee("Alberto", "Sordi", "alsordi",
    LocalDate.of(1990, 3, 10))` chiama un costruttore a **4** argomenti, ma `Referee(name, surname, username,
    password, birthdate)` ne richiede **5** (manca la password cifrata). Inoltre l'oggetto `ref` **non viene
    mai salvato** (nessun `RefereeRepository` iniettato). Vedi 9.3.
- **`.gitignore` (05/10):** esclusi `Database/*.db` e `*.trace.db`.

---

## 5. Template Thymeleaf
`fragments/layout.html`, `error.html`, `index.html`, `login.html`, `home.html`,
`players/{list,form,detail,NoTeamList}.html`, `teams/{list,form,detail}.html`, `static/css/style.css`.
- **Refactor `players/form.html` (05/10):** `th:field="*{...}"` al posto dei `th:value` manuali
  (binding bidirezionale, select enum, messaggi di Bean Validation); rimosso `#dates.format(...)`
  (supporta solo `java.util.Date`, su `LocalDate` dava `TemplateProcessingException`); aggiunti errori
  globali (`#fields.hasGlobalErrors()`) e `readonly` su `username` in modifica.
- **Errori globali (25/10):** ogni form i cui controller usano `br.reject(...)` deve mostrarli, altrimenti
  l'errore è registrato ma invisibile:
  `<div th:if="${#fields.hasGlobalErrors()}"><p th:each="err : ${#fields.globalErrors()}" th:text="${err}"></p></div>`.
- *Mancano:* `templates/coaches/` (10.9), `templates/referees/`, **`templates/matches/`** (il controller
  restituisce già `matches/form`: senza template `/matches/new` dà errore) e lo scouting (12).

---

## 6. Operazioni sul DATABASE
- Ogni cambio di schema (id → UUID, Address embeddable, doppia FK → singola, 13 contatori in
  `Performance`, **tabella `referee` e colonna `referee_1_id` non nulla — 25/10**) richiede di
  **rigenerare** il DB cancellando `Database/VolleyDB.mv.db` e `.trace.db`.
- **Episodio UUID→BIGINT (14/09):** `Feature not supported: "UUID"` e
  `Data conversion error "BIGINT to UUID"` con `ddl-auto=update` su DB vecchio.

---

## 7. Problemi noti risolti
- **Filtro per ruolo** (`findByRole`): conversione con `PlayerRole.valueOf(...)`.
- **Rinomina `Set`→`GameSet`:** corrette le JPQL (`p.set.match` → `p.gameSet.match`), il metodo derivato
  (`findByPlayerIdAndSetId` → `findByPlayerIdAndGameSetId`) e i path Criteria (`root.get("set")` →
  `root.get("gameSet")`). **Lezione:** rinominare un campo di un'entità rompe le query JPQL e i path
  Criteria, che usano il **nome dell'attributo** come stringa e non il getter.
- **`AdminRepository.findByUsernameIgnoreCase`** dichiarato come `Optional<UserAccount>`: Spring Data
  avrebbe fallito all'avvio nel derivare la query. **Corretto** in `Optional<Admin>` (un repository
  restituisce **entità**; il record `UserAccount` lo costruisce il service); import inutilizzato rimosso.
- **`Account` e `extends`/`implements` invertiti (25/10):** `Class 'Referee' must either be declared
  abstract or implement abstract method 'getId()'` — `Referee` non estendeva più `BaseModel`, da cui
  `getId()` ereditato. La forma corretta è `extends BaseModel implements Account`.
- **Query di sovrapposizione — verso della finestra (25/10):** `after`/`before` sono rispettivamente
  inizio (partita − durata) e fine (partita + durata) della finestra: nome ambiguo ma logica corretta.
  In `df2ec96` le variabili sono state rinominate (`windowRefereeStart/End`, `windowTeamStart/End`).
- **Applicati nel push del 25/10 (`940d4ea`):** `@Transactional(readOnly = true)` su `UserAccountService`,
  `MatchService`, `RefereeService`; `@NotNull` su `refereeId`; `Account` implementata da
  Admin/Coach/Player/Referee; `RefereeFormDTO`, `RefereeService.save` (guardia **prima** di
  `passwordEncoder.encode`); cascata a quattro in `UserAccountService`; `MatchService.findAll` con `Sort`.
- **Applicati in `df2ec96`:** `findOwnedBy` + `updatePlayer(teamId, playerId, form)` (3.5); unicità username in
  modifica con `equalsIgnoreCase`; `OnCreate`/`OnUpdate extends Default`; `@DateTimeFormat(iso = DATE_TIME)`
  ed `empty()` in `MatchFormDTO` (import inutilizzati rimossi); finestre `MATCH_DURATION` (3 h) e
  `TEAM_REST` (4 h) in `MatchService.save` con confronti stretti, guardie **prima** dei caricamenti;
  `MatchWebController` con `new`/`create`, `try/catch` e liste di squadre e arbitri nel model.

---

## 8. Come avviare e testare
1. (se lo schema è cambiato) cancellare `Database/VolleyDB.mv.db` e `.trace.db`.
2. `./mvnw clean spring-boot:run`
3. `http://localhost:8080` → coach **`coach`/`coach123`**, admin **`admin`/`admin123`**.
4. Console H2 su `/h2-console` — **riservata all'admin**.

---

## 9. Fotografia dello stato

### 9.1 Architettura attuale
Spring MVC a livelli: **Controller → Service → Repository → Entity**, viste **Thymeleaf**.
- **`model/`** — `Address` (embeddable), `Team`, `Coach`, `Player`, `Admin`, `Referee`, `Match`, `GameSet`,
  `Performance`(+`PerformanceId`), enum `PlayerRole`; id `UUID` da `BaseModel`. Tutte le entità-utente
  implementano `Account` (oggi in `config/`, da spostare in `model/`).
- **`repository/`** — Spring Data JPA + `PerformanceSpecifications`.
- **`service/`** — `PlayerService`, `TeamService`, `CoachService`, `PerformanceService`,
  `MatchService` (lettura + `save` con squadre distinte e guardie di sovrapposizione), `RefereeService`,
  `UserAccountService` (vedi 13.5).
- **`security/`** — `AppUserDetails`, `AppUserDetailsService` (solo adattatore), `config/SecurityConfig`
  (nessuna gerarchia ruoli).
- **`dto/`** — form DTO (+ `MatchFormDTO` con **id**, `RefereeFormDTO`) + `PlayerStatsDTO`/`TeamStatsDTO` +
  `UserAccount`; `validation/OnCreate`,`OnUpdate` (entrambi `extends Default`).
- **`controller/`** — `HomeController`, `PlayerWebController`, `TeamWebController`,
  `CoachWebController` (incompleto), `MatchWebController` (solo `new`/`create`). **Mancano:** qualunque
  controller dell'arbitro.
- **`query/`** — `PerformanceQuery` (Builder → Specification).

### 9.2 Prossimi passi
- **0. Sbloccare compilazione e avvio** (sezione 9.3, punti 1–2).
- **A.** Template `matches/{form,list,detail}`, rotta `GET /matches/list` e `details`, poi `edit`/`update`
  con `MatchService.update(id, form)` (esclusione della partita stessa dalle guardie).
- **B.** Chiudere il **ruolo Arbitro**: arbitro demo nel `DataSeeder` (con `RefereeRepository`/password
  cifrata), controller e template `referees/`, rigenerare il DB.
- **C.** **Riallineare 12.2/12.3** con l'Arbitro; poi pagina e endpoint di **scouting** del coach.
- **D.** Registrazione allenatore (10.9) — applicando anche le convenzioni della sezione 13.
- **E.** Report/analisi: i calcoli ci sono, servono i dati.
- **F.** Rifiniture: **cambio password** (parcheggiato: modificabile da ciascuno e, in prospettiva, gestione
  delle password altrui da parte dell'admin, stile Active Directory — logica in `UserAccountService`, non
  in un `AdminService`); `BusinessRuleException` (13.12); test unitari; spostare `Account` in `model/`;
  documento sull'uso dell'IA e sulle scelte progettuali (10.10).

### 9.3 Verifica del codice pushato — 25/10/2026 (`df2ec96` su `provaDBMS`; precedente su `940d4ea`)
> **SUPERATO (08/11/2026):** i due errori bloccanti sono risolti (query delle squadre con `@Query`; `Referee` del seeder con password e `save`). Stato attuale e punti aperti: **sezione 15**.


**Errori BLOCCANTI (entrambi già presenti in `940d4ea` e ancora aperti)**
1. **Compilazione — `DataSeeder`:** `new Referee("Alberto", "Sordi", "alsordi", LocalDate.of(1990, 3, 10))` ha
   4 argomenti, il costruttore ne vuole 5. Correzione: aggiungere la password cifrata
   (`passwordEncoder.encode("referee123")`) **e salvare** l'arbitro (iniettare `RefereeRepository`).
   L'arbitro va creato in un blocco **indipendente** da "se non esiste il coach demo", altrimenti su un DB
   già popolato non viene mai creato. Senza un arbitro in DB non si può creare nessuna partita.
2. **Avvio — `MatchRepository.existsByteamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(UUID, ...)`:**
   `Match` non ha né un attributo `team` né `teamId` (ha `teamHome` e `teamGuest`), quindi Spring Data
   **non riesce a derivare la query** e l'applicazione si ferma all'avvio con `PropertyReferenceException`.
   Serve una `@Query` (la squadra può essere casa **o** ospite) e il rinomino della chiamata in
   `MatchService.save`:
   ```java
   @Query("select count(m) > 0 from Match m "
        + "where (m.teamHome.id = :teamId or m.teamGuest.id = :teamId) "
        + "and m.matchDateTime > :after and m.matchDateTime < :before")
   boolean existsTeamBetween(@Param("teamId") UUID teamId,
                             @Param("after") LocalDateTime after,
                             @Param("before") LocalDateTime before);
   ```
   `existsByrefereeId…` invece è derivabile (`referee.id`) e parte; per stile è meglio la maiuscola dopo `By`
   (`existsByRefereeId…`).

**Da allineare (non bloccanti, in `df2ec96`)**
- **`MatchWebController`:**
  - `createMatch` ritorna `"/matches/form"` (con barra iniziale) in due punti, mentre `showCreateForm`
    usa `"matches/form"`: uniformare senza barra;
  - `prepareFormModel` pubblica gli arbitri con la chiave **`referee`** (singolare); chiamarla `referees`
    e usare lo stesso nome nel template;
  - il parametro `@AuthenticationPrincipal AppUserDetails userDetails` e il suo import non servono (l'admin
    non ha controlli di appartenenza);
  - `redirect:/matches/list` non ha ancora un handler (404 dopo il salvataggio);
  - il codice errore `"matchRules"` va bene; il template deve mostrare gli errori globali (sezione 5);
  - nessun template `matches/*` nel repo.
- **`MatchService.save`:** i due messaggi per casa e ospite sono identici ("La squadra ha già una partita…"):
  dire quale squadra, o almeno distinguere "di casa"/"ospite"; resta il commento `//TODO: check if it works`;
  `existsBy…` va testato con una partita alle 18:00 e una seconda alle 19:00 (rifiutata) e alle 21:00
  per l'arbitro (con 3 h passa) / alle 23:00 per le squadre (con 4 h passa).
- **`PlayerService.findOwnedBy`:** `@Transactional` superfluo (3.5).
- **`PlayerWebController.editPlayer`:** il `catch` attribuisce ogni `IllegalArgumentException` al campo
  `username` (3.5).
- **`Account` nel package sbagliato** (`config` invece di `model`, vedi 4).
- **Naming:** colonna `referee_1_id` ormai storica: il campo è `referee`, il getter `getReferee()`.
  Uniformare al prossimo cambio di schema (`referee_id`).
- **`Admin.username`** è `nullable = false` ma **senza `unique = true`**, a differenza di Coach/Player/
  Referee: incoerenza (l'unicità globale la garantisce comunque `UserAccountService`).
- **`RefereeService`:** `r.setBirthdate(form.birthdate())` dopo il costruttore è ridondante;
  `updateReferee` → `Referee.updateFromDto` riscrive lo **username senza controllarne l'unicità** (stessa
  questione dei giocatori, ora risolta solo per `PlayerService`); `RefereeRepository` ha un `import
  ...Player` inutilizzato.
- **`Match`:** non ha ancora `@OrderBy("setNumber ASC")` su `gameSets` né `recountSetsWon()` (10.4/13.1).
- **`UserAccountService`:** corretto (cascata, `@Transactional(readOnly = true)`); indentazione di chiusura
  da sistemare.
- **Due `MODIFICHE.md`:** vedi l'avviso in testa.
- **`SecurityConfig`:** invariata dopo `a033588`; restano le pulizie di 3.4.

**Risolto fra `940d4ea` e `df2ec96`:** `OnCreate`/`OnUpdate extends Default`; `@DateTimeFormat` ed `empty()`
in `MatchFormDTO` e import ripuliti; controllo di appartenenza e username in modifica; guardie a finestra in
`MatchService.save` (non più i metodi a orario esatto); `MatchWebController` corretto in `showCreateForm`,
con le liste.

---

## 10. Revisione domain model e scelte progettuali — ricevimento professore

### 10.1 `BaseModel` come classe base — **DECISO: mantenere**
`@MappedSuperclass` (id UUID + `createdAt`), con nota "tutte ereditano TRANNE `Performance`/
`PerformanceId`". Legame = generalizzazione, non associazione.

### 10.2 Getter/setter — **DECISO: mantenere** (il tema è il *dove* sta la logica, vedi 10.4).

### 10.3 `Address` come `@Embeddable` — **APPLICATO**
Non estende `BaseModel`; `Team`/`Match` con `@Embedded`; `AddressRepository` rimosso.
*Residui:* `Match` riusa l'istanza di `teamHome.getAddress()`; consigliati `equals`/`hashCode`.
*Nota runtime:* un embedded con tutte le colonne null torna `null` (gestire con `th:if`).

### 10.4 Comportamenti di dominio — **APPLICATO (parziale)**
`Team.assignCoach`/`Coach.assignTeam` (setter semplici, sincronizzazione solo negli `assign`).
Da portare nel model: `Player.joinTeam/leaveTeam` e `Match.recountSetsWon()`.

### 10.5 Proprietario `@OneToOne` Coach↔Team — **APPLICATO**
Coach proprietario (`@JoinColumn("team_id")`), `Team.coach` con `mappedBy="team"`.

### 10.6 Affiliazione giocatori — **DECISO**
`Team` non conosce i giocatori; affiliazione unidirezionale su `Player.team` (`null` = svincolato).
*Collegato (25/10):* con il controllo di appartenenza, un giocatore senza squadra non è modificabile da
nessun coach; l'affiliazione dei svincolati va decisa a parte.

### 10.7 Utente amministratore — **APPLICATO**
`Admin` + `AdminRepository`; risoluzione username a cascata Admin → Coach → Referee → Player;
credenziali da `application.properties` nel `DataSeeder` (BCrypt). Seed all'avvio, non console H2; Spring
Boot Admin di codecentric non pertinente (monitoraggio, non gestione dati).

### 10.8 Diagrammi — **INDICAZIONI**
Repository e controller non vanno nel domain model; servono un diagramma a package/strati e dei
sequence diagram. `Admin` resta senza associazioni (relazione operativa, non strutturale).

### 10.9 Registrazione allenatore — **APPLICATO lato backend (08/11/2026, vedi 15.5)**
> Il testo che segue descrive lo stato **storico**; mancano ancora il template `coaches/form.html` e la rotta di dettaglio/lista.

Manca `templates/coaches/`; `CoachService.save` è un TODO; il POST `/coaches/register` termina con
`return "no";`; un ramo d'errore rimanda a `players/form`; mancano i `permitAll` per `/coaches/new` e
`/coaches/register`. **Trappola nota:** il costruttore di `Coach` **non** imposta `birthdate`, che è
`@Column(nullable = false)` → va settato esplicitamente dal form, altrimenti violazione NOT NULL.
Quando si scriverà `CoachService.save` vanno applicate le convenzioni della sezione 13 (firma a id dove
serve, cifratura BCrypt della password scelta dall'utente, guardia `isUsernameTaken`).

### 10.10 Uso dell'IA e motivazione delle scelte — **DA FARE (richiesto dal prof)**
(a) log delle interazioni con l'IA; (b) sezione "scelte progettuali" che motivi `UUID` vs `Long`,
`@MappedSuperclass`, `@Enumerated(STRING)`, `@EmbeddedId`, `cascade`/`orphanRemoval`, i `fetch`, le
`@UniqueConstraint`, `Address` embeddable — e ora anche le convenzioni della sezione 13 e la scelta
interfaccia `Account` vs seconda `@MappedSuperclass` (13.13).

### 10.11 Bug di avvio `birthdate` — **RISOLTO**
`coach.setBirthdate(LocalDate.EPOCH)` nel `DataSeeder`.

---

## 11. Architettura "Soluzione A" — separazione Admin / Coach (05/10/2026)

- **Admin:** gestisce l'**accesso dei coach** e l'infrastruttura; in prospettiva calendario partite,
  squadre di campionato e **referto ufficiale dei set**; **console H2** riservata a lui.
- **Coach:** tutto ciò che riguarda la **propria squadra** — anagrafica giocatori e (in arrivo) il
  **rilevamento live delle azioni/`Performance`**.

> **Aggiornamento 25/10/2026:** con il ruolo **Arbitro** il referto dei punteggi non è più dell'admin
> (`/matches/*/score/**` e `/matches/*/sets/**` sono ora REFEREE, vedi 3.4). L'admin crea gli account
> degli arbitri, crea le partite e assegna l'arbitro; il principio resta lo stesso (scritture disgiunte).

**Motivo:** evitare conflitti di scrittura concorrente su H2. Se due coach scoutassero la stessa
partita rischierebbero di sovrascrivere i punteggi condivisi del `GameSet`; tenendo il referto in capo
a un solo ruolo e le sole azioni individuali in capo al coach, le scritture restano separate.

**Gerarchia ruoli rimossa (voluta):** i ruoli hanno permessi **disgiunti**. Effetto positivo: le
rotte `hasRole("COACH")` sono raggiungibili solo dai coach, quindi `CoachService.getCoachTeam(id)` (che
**lancia eccezione** per id non-coach) riceve sempre un id valido → niente `500`.
**Attenzione futura:** reintroducendo la gerarchia servirebbe una guardia su `getCoachTeam`.

---

## 12. Modulo gestione partite + scouting — DISEGNO DECISO (22/10/2026), da riallineare (25/10)

**Stato del codice (25/10, repo `df2ec96` su `provaDBMS`):**
- `MatchFormDTO` con id (`teamHomeId`, `teamGuestId`, `refereeId` `@NotNull`, `matchDateTime` con
  `@DateTimeFormat(iso = DATE_TIME)` e `@Future` solo in `OnCreate`) ed `empty()`; nessun campo indirizzo
  (derivato dalla squadra di casa).
- `MatchService.save`: squadre distinte → finestra arbitro (`MATCH_DURATION` = 3 h) → finestra squadre
  (`TEAM_REST` = 4 h, casa e ospite) → caricamento via `TeamService`/`RefereeService` → `new Match(...)`.
  **Senza** creazione dei set. **Bloccata dall'errore di avvio sulla query delle squadre** (9.3).
- Entità `Referee` + `RefereeService` + `RefereeFormDTO` presenti.
- `MatchWebController` con `new`/`create`. **Mancano** `edit`/`update`/`list`/`details`, i template
  `matches/`, la pagina di scouting e i controller dell'arbitro.

### 12.1 Principio dello scouting
L'obiettivo del progetto sono le **statistiche di giocatori e squadre**; la partita è "sfondo". Quindi:
- **niente** log azione-per-azione, **niente** salvataggio di formazioni, rotazioni o sostituzioni;
- dato **aggregato per set**: una `Performance` per *(giocatore, GameSet)* con i contatori già esistenti;
- **nessuna modifica di schema** — si usano `Match`, `GameSet`, `Performance` così come sono.

### 12.2 Divisione dei ruoli (coerente con la Soluzione A, sez. 11) — **da riallineare**
- **Admin:** crea la partita (squadre, data, **arbitro**) prima dell'inizio. *(Nel disegno del 22/10 creava
  anche i set e inseriva i punteggi: i punteggi ora spettano all'Arbitro, vedi 12.7.)*
- **Coach:** durante la partita **scouta solo la propria squadra**; a "Fine set" salva le `Performance`.
  **Non** tocca i punteggi.
- Il **punteggio del set non entra nel calcolo delle statistiche** (nascono dai contatori di `Performance`),
  quindi chi lo inserisce non influisce sulla rappresentazione dei dati.

### 12.3 Flusso
1. Si crea `Match` (+ i `GameSet`: **punto aperto**, vedi 12.7).
2. Il coach apre la pagina di scouting, che tiene **in memoria lato frontend** i contatori per ogni suo
   giocatore (nessuna scrittura durante il set).
3. Al **"Fine set"**: **una sola** POST col batch `{giocatore, contatori}` → il server crea una
   `Performance(giocatore, GameSet corrente)` **solo per i giocatori con almeno un'azione**, collegandola a
   giocatore e set. Poi si passa al `GameSet` successivo.
4. A fine partita (o durante) i punteggi dei set effettivamente giocati vengono inseriti dall'Arbitro.

**Perché serve un `GameSet` già persistito:** la `Performance` ha chiave composta *(player, GameSet)*;
senza il set il coach non avrebbe a cosa agganciarsi.

### 12.4 Da sviluppare (backend)
> **Aggiornato l'08/11/2026:** `update(id, form)` **non serve più** (la partita si ricrea, vedi 15.3); `edit`, `recreate`, `list`, `details` e `delete` esistono. Restano arbitro e scouting.

- **`MatchService`** — `update(UUID id, MatchFormDTO)` con **esclusione della partita stessa** dalle guardie
  (le tre verifiche in un metodo privato che riceve l'id da escludere, `null` in creazione); decisione sui
  `GameSet` (12.7).
- **`MatchWebController` (ADMIN)** — presenti `new` e `create`; **mancano** `/matches/{id}/edit`,
  `/matches/{id}/update`, elenco e dettaglio. Correzioni residue sulla bozza: view name senza barra
  iniziale, chiave `referees`, parametro `userDetails` inutile (dettagli in 9.3).
- **Controller dell'Arbitro** — `/matches/{id}/play`, `/score/**`, `/sets/**`, `/referee/**`.
- **Scouting coach:**
  - `GET /matches/{id}/scout` → pagina scouting. **Guardia:** la squadra del coach deve giocare quella
    partita (controllo di appartenenza nel service, 13.8); espone solo i propri giocatori.
  - **Endpoint effettivo (implementato, `MatchScoutWebController`):** `POST /matches/{matchId}/scout/sets/{setNumber}`
    → riceve il batch e **crea** le `Performance` di quel `GameSet`; un secondo invio dello stesso set viene
    **rifiutato** (non aggiorna). Contratto completo in **19.7**. *(Resta sotto `/matches/*/scout/**`:
    `/matches/*/sets/**` è dell'arbitro.)*
- **Template** — `matches/{list,detail,form}.html` (admin) + pagina scouting (coach) + pagina arbitro.

### 12.5 Guardie / accorgimenti
> **Aggiornato il 17/11/2026:** il "Fine set" non è idempotente per aggiornamento ma si invia **una sola volta** (il reinvio viene rifiutato), e la `Performance` contiene anche la squadra. Vedi **17.4**.

- **"Fine set" idempotente:** ripremere non deve duplicare — grazie alla PK composta *(player, GameSet)* un
  secondo salvataggio **aggiorna** la stessa riga (`save`/merge).
- **Solo chi ha fatto azioni** finisce in `Performance`; i "set giocati" si deducono dalle `Performance`
  esistenti.
- **Scritture disgiunte:** il coach scrive solo righe `Performance` dei propri giocatori, l'arbitro solo i
  punteggi dei `GameSet` → nessun conflitto concorrente (è il motivo della Soluzione A, sez. 11).
- **DTO del batch "Fine set":** lista per giocatore con `playerId`, `servePoint/serveInPlay/serveError`,
  `attackPoint/attackInPlay/attackError`, `blockPoint/blockInPlay/blockError`, `receiveGood/receiveError`,
  `digGood/digError`; il server risolve il `GameSet` da `{matchId, setNumber}`.

### 12.6 Fuori scope (per chiarezza)
Niente entità Lineup/Rotation/Substitution; niente log evento-per-evento; niente scouting degli avversari.
Il "campo" con posizioni/panchina resta **solo ergonomia dell'interfaccia** per registrare in fretta
(lo sketch verrà implementato quando il backend partite sarà pronto).

### 12.7 Ruolo Arbitro (25/10/2026)
> **Aggiornato il 14/11/2026:** i punti aperti (a) e (b) sono risolti e i controller dell'arbitro esistono. Vedi **16.2**.

- **Entità:** `Referee` (`extends BaseModel implements Account`; `name`, `surname`, `username` unique,
  `password`, `birthdate`, `phone`, `email`; metodo `updateFromDto`), con repository e service snelli;
  `Match.referee` è `@ManyToOne(optional = false)`, colonna `referee_1_id` (nome storico da uniformare;
  getter `getReferee()`): **un solo arbitro per partita**.
- **Creazione degli account:** da parte dell'**admin**. `RefereeFormDTO` = gemello di `PlayerFormDTO`
  **senza password né `confirmPassword`**; `birthdate` con `@DateTimeFormat(pattern = "yyyy-MM-dd")` (come
  Coach e Player, equivalente a `iso = DATE`). `RefereeService.save` fa la guardia `isUsernameTaken`,
  genera una password temporanea, la cifra con BCrypt (la guardia sta **prima** della cifratura) e
  restituisce la temporanea **una sola volta** in chiaro. Poi ciascuno può cambiarla (flusso parcheggiato).
- **Assegnazione alla partita:** dall'admin tramite il form di creazione partita (`refereeId`, `@NotNull`).
- **Compiti:** UI essenziale: due pulsanti punteggio, conteggio timeout e simili; rotte in 3.4.
- **Più partite al giorno:** un arbitro **può** dirigerne più d'una nello stesso giorno (tornei, giornate
  concentrate); il vincolo reale è la **non sovrapposizione** (13.9), non "una al giorno".
- **Controllo di coerenza azioni ↔ punteggio:** valutato superfluo (le statistiche non dipendono dal
  punteggio, 12.2); scelta da motivare in relazione.
- **Punti aperti:** (a) chi crea i `GameSet` e quando — il disegno del 22/10 prevedeva 5 set a 0-0 creati
  in `MatchService.save`; l'alternativa è creare il set 1 quando l'arbitro avvia la partita
  (`/matches/*/play`), tenendo distinte "programmata" e "in corso" ed evitando set orfani se la partita
  viene cancellata; (b) com'è incrociato il punteggio dell'arbitro con `Match.recountSetsWon()` e con
  `Match.homeScore/guestScore`; (c) naming `referee_1_id` da uniformare.

---

## 13. Convenzioni di progettazione consolidate (05/10/2026, agg. 25/10)

Regole trasversali fissate discutendo il codice; sono tutte **motivabili in relazione** (richiesta 10.10).

### 13.1 Ordinamento delle query
`findAll()` **non garantisce alcun ordine**: genera un `select` senza `ORDER BY`, quindi l'ordine lo
decide il DB (e con id `UUID` casuali sembrerebbe comunque arbitrario). Dove l'ordine conta:
- **`Sort` passato dal service** quando l'ordine è una scelta del caso d'uso (es. squadre per nome;
  **applicato** in `MatchService.findAll`: `Sort.by("matchDateTime").descending()`);
- **metodo derivato con `OrderBy`** quando l'ordine è *il* modo canonico di leggere quei dati
  (es. `findAllByOrderByMatchDateTimeDesc`);
- **`@OrderBy("setNumber ASC")`** sulla collezione `Match.gameSets`, così `match.getSets()` torna i set
  in ordine (serve per il referto e per `recountSetsWon()`) — **ancora da aggiungere**.
Sconsigliato ridichiarare `findAll()` con `@Query`: cambia il significato di un metodo ereditato.

### 13.2 Id vs entità ai confini dei service — **convenzione adottata**
- **Confine pubblico del service (chiamato dai controller): si passano gli id.** Il controller ha solo
  id (URL, principal); il service apre la transazione e carica l'entità **gestita**.
- **Dentro il service, o tra service e metodi interni: si passano le entità**, per non ricaricare.
**Motivo concreto:** passare un'entità caricata nel controller funziona oggi **solo grazie a
`open-in-view=true`** (il persistence context resta aperto per tutta la richiesta); con
`open-in-view=false` arriverebbe *detached*. Appoggiare la correttezza a una property è fragile.
**Applicato:** `PlayerService.save(PlayerFormDTO, UUID teamId)` e `addPlayerToTeam(UUID, UUID)`
(prima aveva una firma mista `UUID playerId` + `Team`), con `TeamService` iniettato in `PlayerService`
(nessun ciclo: `PlayerService → TeamService → CoachService → repository`). **Applicato (25/10)** anche a
`MatchFormDTO` (id di squadre e arbitro) e a `MatchService.save`, che li risolve via `TeamService` e
`RefereeService`; `MatchRepository` ha già i metodi per squadra con `UUID teamId` e path
`m.teamHome.id`/`m.teamGuest.id`.
**Nota:** con `@Query` il **nome del metodo non viene interpretato**; per i metodi *derivati* invece il
nome deve corrispondere agli attributi (`existsByteamId…` su `Match` non è derivabile, vedi 9.3); e
`@Repository` su un'interfaccia Spring Data è ridondante.
**Spazi nelle `@Query` concatenate:** `"...WHERE" + "(m..."` produce `WHERE(` e parole attaccate; ogni pezzo deve
finire (o iniziare) con uno spazio esplicito. Per passare ai path per id non basta rinominare il parametro: cambia il
**path** nella JPQL (`m.teamHome.id = :teamId`).

### 13.3 Service vs repository fra aggregati — **convenzione adottata**
Un service usa **il proprio repository** direttamente, e gli **altri aggregati tramite il loro service**
(è lì che stanno "non trovato", regole e logiche derivate: usando il repository altrui le duplichi o le
salti). **Eccezione:** i **cicli fra bean** — i repository non dipendono da nulla, quindi quando due
aggregati devono conoscersi a vicenda uno dei due usa il repository dell'altro.
**Violazione trovata e corretta:** `PlayerWebController` iniettava `CoachRepository` e
`PlayerRepository` per il controllo di username duplicato — un controller che parla con la persistenza,
saltando il service (rompeva il diagramma a strati). *Nota (25/10):* `UserAccountService` interroga i
quattro **repository** (non i service) proprio per questa eccezione: evita cicli fra bean.

### 13.4 Invarianti difese nel service, messaggi nel controller
La regola vive **nel service** (vale per chiunque lo chiami: seeder, test, futuri endpoint), il messaggio
all'utente nel controller. Due modi di portarlo nel form:
- **pre-check nel controller + guardia nel service** (come `PlayerWebController`): l'errore va **sul
  campo** con `rejectValue`; la regola però è scritta due volte;
- **solo guardia nel service + `try/catch` nel controller** (come `MatchWebController`, 13.12): una sola
  copia della regola, errore generale del form. **Scelta preferita per codice nuovo.**
**Accorgimento:** le guardie vanno **prima** di `passwordEncoder.encode(...)`, che è volutamente lento
(BCrypt); e prima dei caricamenti di entità, che costano una query ciascuno.
**Concorrenza:** non gestita di proposito (un solo coach per squadra, doppio invio al massimo); un
eventuale doppio clic si risolve lato template disabilitando il pulsante. Il controllo "check poi insert"
non è atomico: l'unica garanzia vera sarebbe un vincolo `UNIQUE` nel DB, ma copre solo l'uguaglianza
esatta, non le finestre temporali.
**Applicato in `PlayerService.save` e `RefereeService.save`:** guardia sullo username (via
`UserAccountService`) prima della cifratura; in `PlayerService.save` anche il numero di maglia già assegnato.

### 13.5 Unicità globale dello username — `UserAccountService` — **APPLICATO**
Lo username deve essere unico **fra Admin, Coach, Referee e Player**: il vincolo `unique` del DB copre
solo la singola tabella, e una collisione fra tipi diversi renderebbe un utente **non più autenticabile**
(la risoluzione è a cascata e lo "oscurerebbe"). Per non duplicare la cascata né appesantire
`AppUserDetailsService` — che è un **adattatore di Spring Security**, non un service di dominio — la
cascata è estratta una volta sola:
- `dto/UserAccount` (record: `id`, `username`, `password`, `role`);
- `service/UserAccountService` con `findByUsername(String)` (cascata **Admin → Coach → Referee →
  Player**, ordine che è esso stesso una regola di dominio) e `isUsernameTaken(String)`;
- `AppUserDetailsService` ridotto a mappare `UserAccount` → `AppUserDetails`;
- nei repository un `findByUsernameIgnoreCase(String)` che restituisce `Optional<Entità>`.
**Direzione delle dipendenze risultante:** `security → service → repository` (prima sarebbe stata
`service → security`). **Effetto da conoscere:** usando `IgnoreCase`, **unicità e login condividono la
stessa nozione di uguaglianza** e il login diventa case-insensitive (alternativa: normalizzare lo
username in minuscolo al salvataggio). `@Transactional(readOnly = true)` applicato.
**Agganciato in:** `PlayerService.save`/`updatePlayer`, `RefereeService.save`; da agganciare in
`updateReferee` e nella futura `CoachService.save`.
**Password:** `PasswordEncoder` rimane `BCryptPasswordEncoder`; la password si cifra **una volta** al
salvataggio e al costruttore dell'entità si passa quella **cifrata**, mai la temporanea in chiaro
(altrimenti si salva in chiaro, il bug storico di `CoachService`). La verifica è `matches()`, mai `equals()`.

### 13.6 Stile: lambda — **AGGIORNATO 25/10**
Per `Optional` e simili le **lambda sono accettate** (`orElseThrow(() -> new ...)` è ormai idiomatico e
resta com'è in `findById` di `CoachService`, `TeamService`, `PlayerService`, `MatchService`,
`RefereeService`). Dove si preferisce lo stile esplicito (`isPresent()`/`get()`), come in
`UserAccountService`, va bene lo stesso: è una scelta di leggibilità, non una regola.

### 13.7 *(riservato)*

### 13.8 Controllo di appartenenza (ownership) — **convenzione adottata 25/10, APPLICATA in `df2ec96`**
Due livelli distinti di autorizzazione:
- **per ruolo**, in `SecurityConfig`: "un COACH può chiamare `/players/*/update`";
- **per istanza**, nel **service**: "questo coach può toccare *questo* giocatore?".
`AppUserDetails` dice **chi** è l'utente, non a quale squadra appartiene un giocatore: fornisce l'**input**
(id), il confronto con i dati lo fa il service.
```java
public Player findOwnedBy(UUID playerId, UUID teamId) {
    Player p = findById(playerId);
    if (p.getTeam() == null || !p.getTeam().getId().equals(teamId))
        throw new AccessDeniedException("Il giocatore non appartiene alla tua squadra");
    return p;
}
```
`AccessDeniedException` di Spring Security diventa un **403** senza altro codice: **non va catturata**
nel controller e non deve essere intercettata da un `@ControllerAdvice` generico. Il `teamId` si risolve
**a ogni richiesta** dal coach loggato e **non** si mette in `AppUserDetails` (resterebbe vecchio se il
coach crea o cambia squadra dopo il login). Il controllo sta nel service e non nel controller perché ogni
nuovo endpoint che tocca un giocatore (cancellazione, stato, scouting) lo erediterebbe, invece di doverselo
ricordare. Alternativa scartata: `@PreAuthorize` con `@EnableMethodSecurity` (più macchinario del
necessario). Per le partite non serve: le gestisce solo l'admin. Lo stesso principio varrà per
`GET /matches/{id}/scout` (la squadra del coach deve giocare quella partita). Il metodo è una lettura:
niente `@Transactional` di scrittura (eredita `readOnly = true` dalla classe).

### 13.9 Regole di dominio sulle partite — **DECISE 25/10, APPLICATE in `MatchService.save` (`df2ec96`)**
In `MatchService.save`/`update`, nell'ordine, **prima dei caricamenti**:
1. **le due squadre devono essere diverse** (relazione fra campi: non esprimibile con una singola
   annotazione; difesa nel service, eventuale `@AssertTrue` nel DTO come aiuto in più);
2. **l'arbitro non può avere un'altra partita in sovrapposizione**;
3. **nessuna delle due squadre può avere un'altra partita in sovrapposizione**.
**Sovrapposizione = inizi a meno di una durata fissa** (`Match` ha solo l'orario d'inizio, non la durata):
`MATCH_DURATION` = 3 h per l'arbitro, `TEAM_REST` = 4 h per le squadre (più lungo: una squadra ha bisogno di
riposo). Costanti nominate nel service: una sola riga da cambiare. Finestra `[dt − D, dt + D]` con confronti
**stretti** (`>`/`<`), così una partita può iniziare esattamente allo scadere. Più partite al giorno
**ammesse** (tornei); "una al giorno" sarebbe un'approssimazione sbagliata.
**Stato:** la logica del service è a posto; **la query delle squadre non parte** (9.3, blocco n. 2).
**In modifica** le query devono **escludere la partita stessa** (non ancora implementato).
**`@Future` su `matchDateTime`:** limitato alla creazione (`groups = OnCreate`); da rivedere se si vorrà
registrare partite già giocate a posteriori.

### 13.10 Gruppi di validazione — `OnCreate` / `OnUpdate extends Default` — **APPLICATO in `df2ec96`**
Un vincolo senza `groups` appartiene a `Default`; `@Validated(OnCreate.class)` valida **solo** il gruppo
indicato e quelli che estende. Con `public interface OnCreate extends Default {}` i vincoli comuni si
scrivono una volta (senza gruppo) e valgono in creazione e modifica; solo quelli specifici portano il
gruppo (es. `@Future`, `confirmPassword`). Senza l'`extends`, `@Validated(OnCreate.class)` **spegne in
silenzio** tutti i `@NotNull` senza gruppo. Un semplice `@Valid` valida solo `Default`: i vincoli
`groups = OnCreate.class` vengono ignorati. Nei controller: `@Validated(OnCreate.class)` in creazione,
`@Validated(OnUpdate.class)` (o `@Valid`) in modifica.

### 13.11 Binding di date e ore — **APPLICATO**
`@DateTimeFormat` agisce **solo sul binding** HTTP↔Java e il suo `pattern` è fisso (non si adatta alla
regione). `<input type="date">` invia sempre ISO anche se mostra la data localizzata. Quindi per i
`LocalDate` (birthdate) i DTO usano `@DateTimeFormat(pattern = "yyyy-MM-dd")`, equivalente a
`iso = DateTimeFormat.ISO.DATE`; per i `LocalDateTime` serve
**`@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)`** (`<input type="datetime-local">` invia
`2026-10-25T18:00`): senza annotazione Spring Boot usa un formato locale e il submit fallisce con errore di
conversione. Applicato a `MatchFormDTO.matchDateTime`.
In Thymeleaf `#temporals` richiede `thymeleaf-extras-java8time`; `#dates` solo per `java.util.Date`.

### 13.12 Eccezioni di dominio → errore nel form
> **APPLICATO l'08/11/2026:** la `BusinessRuleException` proposta qui esiste ed è usata in tutti i service, con `ResourceNotFoundException` e `GlobalExceptionHandler`. Vedi **15.2**.

Le guardie dei service lanciano un'eccezione col **messaggio già pronto**; il controller la intercetta
**in ogni rotta di scrittura** (`create`/`update`, circa 8 punti fra Player, Coach, Referee, Match) e la
mostra:
```java
try { matchService.save(form); }
catch (IllegalArgumentException e) {
    result.reject("matchRules", e.getMessage());
    return loadFormLists(model);      // ricarica squadre e arbitri
}
```
Un solo `catch` per rotta, qualunque sia la guardia scattata (il testo viaggia nell'eccezione). **Senza
`catch`** l'utente vede la pagina d'errore 500 e perde i dati inseriti. Il template deve mostrare gli
errori globali (sezione 5). Il `BindingResult` va **subito dopo** il parametro validato. Dopo un errore
vanno **ricaricate le liste** dei menu (squadre, arbitri), altrimenti il form torna con select vuoti.
**Proposta (da decidere):** una `BusinessRuleException extends RuntimeException` propria, così i controller
catturano solo le violazioni di dominio e un vero bug (`IllegalArgumentException` lanciata da Spring o da
una libreria) resta un 500 visibile. **Caso concreto già presente:** in `PlayerWebController.editPlayer`
il `catch (IllegalArgumentException)` attribuisce al campo `username` anche l'errore "Giocatore specificato
non trovato" di `findById`. Un `@ControllerAdvice` serve solo per una pagina d'errore generica, non per
rimandare l'utente al form con i dati.
**Quando non serve il controller:** vincoli esprimibili sul DTO (`@NotNull`, `@AssertTrue` fra campi)
restano nella bean validation; i `catch` restano per le regole che richiedono il DB.

### 13.13 Interfaccia `Account` — **APPLICATO 25/10**
```java
public interface Account {
    UUID getId();
    String getUsername();
    String getPassword();
    void setPassword(String password);
}
```
Implementata da `Admin`, `Coach`, `Player`, `Referee` come `extends BaseModel implements Account`:
`getId()` è già fornito da `BaseModel`, gli altri metodi dai getter/setter esistenti (**nessun codice
nuovo**; `@Override` aiuta a diagnosticare mancate corrispondenze). Dà **polimorfismo** (codice che tratta
un qualunque account) ma **non toglie duplicazione**: un'interfaccia non può contenere stato d'istanza
(i campi sono implicitamente `public static final`) e per JPA è invisibile, quindi i campi restano nelle
classi. **Posizione:** oggi in `config/`; va in `model/` (il dominio non deve dipendere dalla
configurazione).
**Alternativa valutata e scartata:** una seconda `@MappedSuperclass` (`AccountModel extends BaseModel`) con
`name`, `surname`, `username`, `password`, `birthdate`. Toglierebbe ~60 righe di getter/setter ma
introdurrebbe un **secondo livello di ereditarietà**, proprio dove il prof aveva detto "base entity: no
subclassing"; **non darebbe comunque l'unicità globale dello username** (ogni sottoclasse ha tabella e
colonne proprie, quindi `UserAccountService.isUsernameTaken` resterebbe necessario); e imporrebbe campi a
chi non li ha (`Admin` non ha `birthdate`/`phone`/`email`). Da citare in relazione come scelta motivata.

---

## 14. Prototipo di design — area Coach (21/10/2026, agg. 22/10)

- **Cos'è:** prototipo **HTML cliccabile** pubblicato come Artifact privato su claude.ai,
  **separato dal codice del progetto** (dati finti, nessun Thymeleaf né backend). Serve a decidere il
  design dell'applicazione da mostrare al professore, prima di scriverlo nei template reali.
- **URL:** https://claude.ai/artifact/U5k8cYJHTSjwJmVtnLExMX (privato: va condiviso dal menu *Share*
  della pagina per farlo vedere ad altri).
- **Base di design:** **colori del sito attuale** (blu royal su grigio chiaro, da `static/css/style.css`),
  tipografia **Barlow**; **accenti arancioni in stile palla Mikasa** (logo-pallone + dettagli).
- **Ruoli e permessi (consultazione pubblica):** ruolo **Ospite** (non registrato) accanto all'**Allenatore**.
  Squadre, rose e **statistiche sono pubbliche per tutti**; la **modifica** è riservata al coach e **solo per la
  propria squadra**. Dimostrati dal vivo con un interruttore demo (Ospite/Allenatore, con/senza squadra):
  "Crea squadra" sparisce a squadra assegnata, azioni bloccate senza squadra, sola lettura sulle squadre altrui.
- **Statistiche con grafici a torta:** per ogni giocatore i **5 fondamentali** — Battuta, Ricezione, Attacco,
  Muro, Difesa — con profondità **3** (punto/in campo/errore) per Attacco/Battuta/Muro e **2** (buono/errore)
  per Ricezione/Difesa, **allineata a `Performance`** (`attack/serve/blockPoint·InPlay·Error`,
  `receiveGood/Error`, `digGood/Error`). Torta con efficacia % al centro e dati puri + % accanto. Nelle
  statistiche **di squadra** compaiono sempre **tutti e 5** (anche vuoti).
- **Schermate:** dashboard azioni; scheda squadra (rosa + statistiche, pubblica); scheda statistiche giocatore;
  crea/modifica squadra e giocatore; cerca giocatori (tutte le squadre) e cerca squadre.
- **Interfaccia di scouting (campo):** sketch acquisito ma **non ancora prototipato**; verrà fatto quando il
  backend partite sarà pronto (vedi 12). Disegno dati concordato: variabili per giocatore accumulate lato UI,
  create in `Performance` a "Fine set".
- **Prossimi passi:** feedback sul design; eventuale estensione al Giocatore **e all'Arbitro** (pagina
  essenziale con punteggi e timeout); poi **porting nei template Thymeleaf veri** (permessi via
  `sec:authorize` + flag "ha squadra").

---

## 15. Aggiornamento 08/11/2026 — da `df2ec96` a `cff3aa1`

> **Come è stato verificato:** lettura del codice da un clone aggiornato di `origin/provaDBMS` a ogni push
> (`9eaa30b` *Fix TeamService, finish Match and exceptions*, `ce3d620` *Finished coach, security uniform*,
> `cff3aa1` *Fixes before continue*). **La compilazione non è stata provata** (dall'ambiente della verifica
> Maven Central non è raggiungibile): "a posto" significa "coerente alla lettura", non "compila".
>
> **Questa sezione prevale sulle precedenti** dove c'è contrasto (3.4, 3.5, 4, 9.2, 9.3, 10.9, 12.4, 13.12:
> ciascuna ha un rimando qui).

### 15.1 Divisione del lavoro e contratto col frontend
- **Frontend** (template, CSS, JS, popup di errore): compagno di gruppo, branch `front-end`. **Backend**: Pietro.
- Il **contratto** fra i due sono gli URL (15.6) e i nomi degli attributi del model. Verificati su `cff3aa1`:

| Pagina | Attributi del model |
|---|---|
| `players/form` | `playerForm`, `roles`, `formAction` |
| `teams/form` | `teamForm`, `formAction` |
| `coaches/form` | `coachForm`, `formAction` (stesso template per registrazione e modifica: in modifica la data di nascita è `readonly` e i campi password non compaiono) |
| `matches/form` | `matchForm`, `formAction`, `teams`, `referee` *(da rinominare `referees`: va concordato col frontend)* |
| `players/list`, `players/NoTeamList` | `players`, `roles` |
| `teams/list` | `teams` |
| dettagli | `player` + `stats`; `team`; `match` (view `matches/detail`) |
| messaggi (flash) | `successMessage`, `errorMessage`, e `tempPassword` dopo la creazione di un giocatore |

- Ogni form deve mostrare gli errori globali e di campo: `#fields.allErrors()` li comprende entrambi (è il box
  già presente in `players/form.html` e `teams/form.html`). **Nessun template mostra ancora `errorMessage`.**

### 15.2 Gestione degli errori — DECISO e APPLICATO (supera 13.12)
- Nuovo package **`exception/`**:
  - `ResourceNotFoundException` — "non trovato"; lanciata dai `findById` di Match, Team, Player, Coach, Referee;
  - `BusinessRuleException` — regola di dominio violata, col **messaggio già pronto per l'utente**;
  - `GlobalExceptionHandler` (`@ControllerAdvice`) — gestisce **solo queste due**: flash `errorMessage` +
    redirect al `Referer` (fallback `/`).
- **Politica:** il service lancia; il controller delle rotte *con form* cattura `BusinessRuleException`, fa
  `br.reject(...)` (errore **globale**) e rimanda lo stesso form **con i dati inseriti**; l'handler globale è la
  rete di sicurezza per le rotte senza form (es. cancellazione) e per i "non trovato".
- **Mai** un handler su `Exception` o `RuntimeException`: inghiottirebbe l'`AccessDeniedException`, che deve
  restare un 403.
- **Perché una `BusinessRuleException` propria:** `IllegalArgumentException` la lanciano anche JDK e Spring; un
  `catch` generico mostrerebbe all'utente un bug vero come errore di form, e confondeva "non trovato" con
  "regola violata" (caso concreto: `editPlayer` attribuiva allo `username` anche "Giocatore non trovato").
  `PerformanceQuery` mantiene `IllegalArgumentException` (è un errore di programmazione, non di dominio).
- **Errori globali, non sul campo (scelta di uniformità).** Valutata l'alternativa di far portare alla
  `BusinessRuleException` il nome del campo (`rejectValue`): **non applicata**. Motivo: tutte le pagine devono
  comportarsi allo stesso modo; l'unica eccezione rimasta è `PlayerWebController` (15.7).
- **Popup — idea decisa, da realizzare (frontend):** modal Bootstrap centrato per gli errori "importanti"
  (globali e flash `errorMessage`), toast per `successMessage`; gli errori dei **campi** restano accanto al campo.
  Frammento parametrico `errorModal(messages)`: nel layout con `${errorMessage}`, nei form dentro il
  `<form th:object>` con `${#fields.globalErrors()}` (`#fields` funziona solo dove c'è un oggetto legato).
  **Bootstrap non è ancora nel progetto** (`layout.html` carica solo `/css/style.css`).
- **Dove stanno le regole (service o controller):** le regole di dominio nel **service** — stessa transazione di
  controllo e scrittura, valgono per ogni chiamante (seeder, altre rotte, test), il controller non deve toccare
  repository, testabili senza MVC. L'unica garanzia vera contro le race resta un vincolo `UNIQUE` nel DB (il
  controllo del service serve a dare un messaggio leggibile). Nel **controller** restano solo le cose legate alla
  richiesta web: binding e validazione del DTO, conferma password (esiste solo nel form), redirect/navigazione,
  traduzione dell'eccezione in errore. Un pre-controllo duplicato nel controller ha senso solo per avere
  l'errore *accanto al campo*.

### 15.3 Partite
- **Decisione: nessuna modifica, la partita si ricrea.** `/matches/{id}/edit` precompila il form
  (`MatchFormDTO.fromEntity`) e invia a `/matches/{id}/recreate`; `MatchService.recreate` è un solo
  `@Transactional`: `delete` → `flush` → `save` (se la nuova viola le regole, il rollback ripristina la vecchia).
  `update(id, form)` e l'esclusione della partita stessa dalle guardie (12.4, 13.9) **non servono più**.
- **Cancellazione:** solo se la partita non ha set e non è già iniziata (`BusinessRuleException`); conferma con
  un modal (POST con token CSRF, `th:action`).
- **Ricerca con Specifications** (filtri combinabili): `MatchRepository extends JpaSpecificationExecutor<Match>`;
  `MatchSpecifications` (`forTeam`, `forCity`, `fromDate`, `toDate`); `query/MatchQuery` (Builder, scambia
  `from`/`to` se invertiti, `toSpecification()` con `reduce(Specification.allOf(), Specification::and)`);
  `MatchService.search(MatchQuery)` ordinata per data decrescente. Due `forTeam` combinati = scontro diretto.
  Semantica date: `from` = `atStartOfDay`; `to` inclusivo = `plusDays(1).atStartOfDay` con `<`. Il filtro per
  esito (vittorie/sconfitte) si farà quando si potranno inserire i punteggi.
- **Query di sovrapposizione:** in `MatchRepository` restano le due `exists...`; quella delle squadre è una
  `@Query` con `(m.teamHome.id = ?1 or m.teamGuest.id = ?1) and ...` — la prima versione senza parentesi
  aveva un bug di precedenza `AND`/`OR`. Questo risolve il blocco di avvio n. 2 di 9.3.
- **Rotte `MatchWebController`:** `GET /new`, `POST /create`, `GET /{id}/edit`, `POST /{id}/recreate`,
  `GET /list` (filtri `team1`, `team2`, `from`, `to`, `city`), `GET /{id}/details`, `POST /{id}/delete`.
- **Aperti:** (a) `deleteMatch` mostra "Partita cancellata" **anche quando la cancellazione è rifiutata** (il flash
  di successo è fuori dal `try`) — segnalato l'08/11, **non corretto in `cff3aa1`**; (b) chiave `referee` →
  `referees` (15.1); (c) template `matches/{form,list,detail}.html` assenti (frontend).

### 15.4 Squadre
- `TeamService`: nome unico (`existsTeamByName`, `existsTeamByNameAndIdNot`) → `BusinessRuleException`.
- **Falla trovata e corretta:** `/teams/{id}/edit` e `/update` richiedevano il ruolo COACH ma non l'appartenenza:
  qualunque coach poteva modificare qualsiasi squadra scrivendone l'id. Ora `TeamService.findOwnedBy(teamId,
  coachId)` (→ `AccessDeniedException`, 403) e `updateTeam(teamId, coachId, form)`; il controller passa
  `userDetails.getId()` in GET e POST.
- **Trappola:** `BindingResult` deve stare **subito dopo** il form validato; con `@AuthenticationPrincipal` in
  mezzo Spring lancia `IllegalStateException` alla prima richiesta.
- **Livelli di autorizzazione:** `SecurityConfig` risponde a "sei un coach?", il service a "è la tua squadra?";
  non sono ridondanti. La stessa funzione serve GET e POST (regola scritta una volta).
- **Consigliate, non verificate:** `existsByNameIgnoreCase`; regola "un coach, una squadra" nel service invece
  che nel controller; rinomina `CreateTeam` → `createTeam`; chiave flash `successMessage` (applicata).

### 15.5 Allenatori — chiude 10.9 lato backend
- `CoachService`: `save` (username libero via `UserAccountService`, **maggiorenne**, BCrypt, phone/email),
  `findOwnedBy(coachId, requesterId)`, `updateCoach(coachId, requesterId, form)`; `findById` →
  `ResourceNotFoundException`.
- **Data di nascita non modificabile** (decisione): `Coach.updateFromDto` imposta solo nome, cognome, username,
  phone, email — **non** `birthdate` né password. L'età si controlla una volta sola, in registrazione.
- `CoachFormDTO`: `password`, `confirmPassword`, `birthdate` richiesti solo con `OnCreate` (`@NotNull(groups =
  OnCreate.class)`); `fromEntity` lascia le password vuote. `@Validated(OnUpdate.class)` in modifica.
- `CoachWebController` (solo `CoachService` nel costruttore): `GET /coaches/new`, `POST /coaches/register`
  (mismatch password con `rejectValue("confirmPassword", ...)`, poi flash `successMessage` e redirect a
  `/login`), `GET /coaches/{id}/edit`, `POST /coaches/{id}/update` (redirect a `/coaches/{id}/details`).
- `SecurityConfig`: `permitAll` per `/coaches/new` e `/coaches/register`; `hasRole("COACH")` per
  `/coaches/*/edit` e `/coaches/*/update`.
- **Aperti:** `templates/coaches/form.html` (data `readonly` con `th:value`, altrimenti dopo un errore appare
  vuota; niente password in modifica); **rotta di dettaglio e lista** (da decidere: pubblica o riservata; non
  mostrare email, telefono, username, data di nascita in una pagina pubblica) — finché non esiste, il redirect
  dopo l'update dà 404; se l'username cambia, il principal in sessione resta il vecchio fino al nuovo login.

### 15.6 Sicurezza e URL
- **Stile URL uniformato:** `/entità/{id}/azione` (`/{id}/edit`, `/update`, `/delete`, `/recreate`,
  `/details`). Cambiati mapping e redirect di Team, Match, Player e Coach; regole `permitAll` GET:
  `/teams/*/details`, `/players/*/details`, `/matches/*/details`.
- **`**` nel mezzo di un pattern non è ammesso** (PathPattern, Spring 6): `"/matches/**/details"` fa fallire
  l'avvio con `PatternParseException`. Corretto; `**` solo in coda.
- **Slash finale.** In Spring 6 `/x/details` e `/x/details/` sono URL **diversi**. Decisione: **mai slash
  finale**. In `cff3aa1` ne restano tre: `@GetMapping("/{playerId}/details/")` e il redirect
  `/players/{id}/details/` in `PlayerWebController` (riga ~124/167), il redirect `/teams/{id}/details/` in
  `TeamWebController` (riga ~103, dà **404** dopo ogni modifica di squadra); la regola `permitAll`
  `/players/*/details` non coincide con l'URL con slash.
- **Link nei template** ancora al vecchio stile: `teams/list.html:51`, `players/list.html:67`,
  `players/NoTeamList.html:46` → al frontend.
- **Ordine delle regole:** vince la **prima** che corrisponde; H2 prima delle GET pubbliche, le GET pubbliche
  abbastanza precise da non coprire le rotte admin, `anyRequest().authenticated()` per ultima.
  `HttpMethod.GET` è il verbo HTTP: le regole valgono uguali con HTTPS.
- **Pulizia ancora da fare in `SecurityConfig`:** import inutilizzati (`RoleHierarchy`, `RoleHierarchyImpl`,
  `Admin`), campo `userDetailService`, `//TODO: URL MAPPING PER REFEREE`, commento sulla console H2
  ("ripristinato a permitAll" ma la regola è `hasRole("ADMIN")`).

### 15.7 Giocatori
- `PlayerService.findOwnedBy` non è più `@Transactional` (era una lettura); `createPlayer` ha il `try/catch`
  anche attorno a `save`; i `catch` ora prendono `BusinessRuleException`.
- **Decisione 08/11: `PlayerWebController` resta com'è.** Differenze note rispetto agli altri controller:
  username e numero duplicati sono errori **di campo** (`rejectValue`) con pre-controlli nel controller;
  il `catch` di `editPlayer` attribuisce sempre l'errore allo `username` (giusto finché `updatePlayer` rifiuta
  solo per quello); `PlayerService.updatePlayer` **non controlla il numero di maglia** (lo fa solo il
  controller). Quando il frontend mostrerà gli errori, i Player si comporteranno diversamente dagli altri.

### 15.8 `DataSeeder`
- L'errore di compilazione descritto in 4 e 9.3 è **risolto**: `new Referee(..., passwordEncoder.encode("test1234"), ...)` e
  `refereeRepository.save(ref)`.
- **Aperti:** il blocco sta ancora dentro `if (coach demo non esiste)` — su un DB già popolato l'arbitro non
  viene creato (renderlo indipendente); il "secondo coach demo" annunciato il 05/10 non c'è.

### 15.9 Repository
> **Risolto il 19/11/2026:** file `DB.*` tolti e aggiunti al `.gitignore` (18.1).

- **`DB.log`, `DB.properties`, `DB.script` nella radice sono tracciati da git ma non servono.** Sono file di
  **HSQLDB 2.7.3** (marzo 2026, commit `1b810b9 db-1`); l'applicazione usa **H2** su `./Database/VolleyDB`
  (cartella non tracciata; `.gitignore` esclude `Database/*.db` e `*.trace.db`). Da togliere con
  `git rm --cached DB.log DB.properties DB.script` e da aggiungere al `.gitignore`.
- **Condividere i dati tra i membri del gruppo:** non tramite file di database versionati (cambiano a ogni
  avvio, generano conflitti, e con `ddl-auto=update` lo schema diverge fra branch); i dati comuni vanno nel
  `DataSeeder`, riproducibile da chiunque.
- `hibernate-community-dialects` è in `pom.xml`: da verificare se serve ancora (residuo di HSQLDB?).

### 15.10 Aperti e prossimi passi (in ordine di urgenza)
> **Aggiornato il 14/11/2026:** risolti i punti 1, 5 (tranne il seeder) e 6 per la parte arbitro. Stato attuale in **16.6 e 16.7**.

1. Slash finale in tre punti (15.6) e `deleteMatch` (15.3).
2. Link dei template al nuovo stile e chiave `referees` → frontend (15.1, 15.6).
3. Togliere i file `DB.*` dal repository (15.9).
4. Coach: template, rotta di dettaglio e lista, riga in `SecurityConfig` (15.5).
5. Arbitro: controller e template `referees/`, guardia sullo username in `updateReferee`, blocco indipendente nel
   seeder (15.8).
6. Scouting e arbitro in partita (sezione 12): endpoint "Fine set" in batch, punteggi, creazione dei `GameSet`.
7. Rifiniture: spostare `Account` in `model/`; uniformare `referee_1_id`; pulizia di `SecurityConfig`;
   messaggi duplicati con testi diversi ("Lo username…" / "L'username…") in costanti; refuso nel messaggio della
   password in `CoachFormDTO`; i record stampano la password nel `toString()` (non loggare il form);
   documento sull'uso dell'IA e sulle scelte progettuali (10.10); test unitari.
8. **Da provare in locale:** `./mvnw clean spring-boot:run` (compilazione e avvio non verificati qui);
   rigenerare `Database/VolleyDB.mv.db` se lo schema è cambiato.

---

## 16. Aggiornamento 14/11/2026 — da `cff3aa1` a `4d88a79`

> **Come è stato verificato:** lettura del codice da un clone aggiornato di `origin/provaDBMS` a ogni push
> (`1973681` *RefereeWebController*, `385eab2`, `9b99bb7`, `92a67f3` *MatchPlayController*, `babe6a0` *moved
> forms*, `91f314f` *details*, `63399dd` *TeamDetails*, `77e1400` e `4d88a79` *UUID in performance*).
> **Compilazione non provata**, come per la sezione 15.
>
> **Questa sezione prevale sulle precedenti** dove c'è contrasto (12.7, 15.3, 15.10).

### 16.1 Punti di 15.10 risolti
- **Slash finali** rimossi (mapping e redirect del dettaglio giocatore, redirect dopo la modifica squadra).
- **`deleteMatch`:** `return` nel `catch`, quindi niente "Partita cancellata" dopo un rifiuto.
- **`SetRepository`:** `:scoreThreshold` ora coincide con `@Param("scoreThreshold")`. Spring Data verifica
  all'avvio che ogni `@Param` compaia nella query: con il refuso l'applicazione non sarebbe partita.
- **`RefereeService.updateReferee`:** guardia sullo username con `equalsIgnoreCase` (con `equals` un cambio
  solo di maiuscole veniva rifiutato). Ricerca arbitri con `findBySurnameContainingIgnoreCase`.
- **`GlobalExceptionHandler`:** un solo metodo `@ExceptionHandler({ResourceNotFoundException.class,
  BusinessRuleException.class})` con parametro `RuntimeException`. Le eccezioni gestite sono **quelle elencate
  nell'annotazione**; il tipo del parametro serve solo a riceverle. Senza la lista Spring dedurrebbe le
  eccezioni dal parametro e catturerebbe tutto, `AccessDeniedException` compresa. Il redirect passa da
  `safeBack`: solo percorsi dello stesso host (niente redirect verso altri siti), e `/` se il `Referer` coincide
  con la pagina che ha fallito (niente cicli) o è malformato.
- **Stile dei `try/catch` (convenzione):** il ramo d'errore esce subito con `return`, il messaggio di successo
  sta in fondo. Mai un `successMessage` dopo un `catch` che non esce.
- **Motivazione della ricreazione** (commento in `MatchWebController`): la modifica avrebbe richiesto una
  seconda versione delle query di sovrapposizione, che escludesse la partita stessa; la ricreazione riusa la
  creazione invariata e limita le modifiche alle partite non iniziate. Costi: nuovo id, `createdAt` rigenerato.

### 16.2 Arbitro
- **Gestione degli account (ADMIN): `RefereeWebController` su `/referees`.** `GET /new`, `POST /create` (flash
  `tempPassword`), `GET /{id}/edit`, `POST /{id}/update`, `GET /list` (filtro per cognome parziale),
  `GET /{id}/details`. Niente controllo di appartenenza (lo usa solo l'admin) e niente cancellazione (un arbitro
  assegnato a partite non si può cancellare: `Match.referee` è `optional = false`).
- **L'arbitro in partita: `MatchPlayWebController`.** È un controller separato perché le rotte stanno sotto
  `/matches/{id}/...`, che un controller con prefisso `/referees` non può ospitare:
  - `GET /referees/matches` — le partite assegnate (`MatchService.findAssignedTo`, query
    `findByRefereeIdOrderByMatchDateTimeAsc`);
  - `GET /matches/{id}/play` — pagina di gioco; `POST /matches/{id}/play` — avvio;
  - `POST /matches/{id}/sets/{n}/close` — chiusura del set con `GameSetDTO(teamHomePoints, teamGuestPoints)`
    (`@NotNull @Min(0)`: i negativi non arrivano al model).
  - Errori: l'avvio fa redirect con flash `errorMessage` alla stessa pagina di gioco (GET e POST sullo stesso URL
    sono rotte diverse: nessun ciclo); la chiusura del set rimostra il form con `br.reject` e **ricarica** la
    partita dal service (dopo il rollback l'oggetto in memoria può contenere i punti rifiutati; **corretto il 26/11/2026** in `Match.closeCurrentSet`, che ora ripristina i punti prima di rifiutare, vedi 19.1).
- **Model `Match`:** `@OrderBy("setNumber ASC")` sui set; `start()` (rifiuta se già avviata, crea il set 1);
  `getCurrentSet()` (`null` se non avviata); `recountSetsWon()` (`homeScore`/`guestScore` = set vinti);
  `closeCurrentSet(home, guest)` (partita non conclusa, set aperto, punteggio regolare, poi ricalcolo e set
  `n+1` se nessuno è a 3). I set si salvano in cascata: niente `SetController`, e `SetRepository` resta solo
  per le query statistiche. Tolti i setter dei punteggi (derivati dai set), mantenuti i getter (servono al
  frontend).
- **Stato derivato, nessun campo nuovo:** programmata = nessun set; in corso = ultimo set non finito;
  finita = una squadra a 3 set.
- **`GameSet.isFinished()` con regola stretta:** `winner == max(target, loser + 2)`, con target 25 (15 al
  quinto set). Il vincente deve avere esattamente 25 se l'altro è sotto di almeno 2, altrimenti esattamente 2
  punti in più. Accetta 25-23, 27-25, 15-13; rifiuta 30-10, 26-20, 28-25, che la regola precedente
  (`>= 25 && scarto >= 2`) considerava finiti. Un solo metodo valida l'input e legge lo stato.
- **`MatchService`:** `findRefereedBy(matchId, refereeId)` → 403 se non è l'arbitro assegnato;
  `start` con finestra **[orario previsto, orario + 1 h]** (`MATCH_WINDOW`); `closeSet` controlla che `n` sia il
  set in corso, così un doppio invio (il secondo POST porta il numero del set già chiuso) viene rifiutato invece
  di chiudere il set successivo con gli stessi punti.
- **`delete` rifiuta solo le partite con set (supera 15.3).** Una partita passata ma mai avviata (rinvio,
  squadra assente, arbitro in ritardo oltre l'ora) si può cancellare o ricreare con una nuova data; con la
  vecchia regola sull'orario sarebbe rimasta bloccata per sempre.
- **Decisioni:** l'arbitro invia il **punteggio finale del set**, non punto per punto (può correggere prima di
  confermare; stesso schema del "Fine set" del coach); conferma nella pagina prima della chiusura; **nessuna
  correzione dei set chiusi** (cambierebbe vincitore, set successivi e prestazioni collegate); timeout non
  modellati.
- **12.7 punti aperti (a) e (b): risolti.** Il set 1 nasce all'avvio da parte dell'arbitro, i successivi alla
  chiusura del precedente; `homeScore`/`guestScore` sono i set vinti ricalcolati da `recountSetsWon()`.

### 16.3 Dettagli e dati personali (`dto/details`)
- **Principio:** il **backend decide cosa è lecito vedere** (i campi privati non arrivano al template), il
  template decide come presentarlo. Thymeleaf gira sul server, quindi anche una condizione nel template non manda
  dati al browser; il DTO serve a non affidare la regola a chi scrive il template, che ora è un altro membro del
  gruppo. Nasconderli con CSS o JavaScript invece non protegge nulla.
- **Regole adottate:** telefono ed email visibili agli utenti **loggati**, non ai visitatori anonimi; data di
  nascita del **coach** solo al coach stesso, del **giocatore** pubblica (scelta); dettaglio **arbitro** solo
  all'admin.
- **DTO:** `CoachDetailsDTO.revealDetails(c, owner, showContacts)`, `PlayerDetailsDTO.revealDetails(p,
  editable, showContacts)`, `RefereeDetailsDTO.fullDetails(r)`, `TeamDetailsDTO.showDetails(t, editable)`
  (indirizzo e coach per nome e id, senza i suoi contatti), `PlayerRosterDTO.of(p)` (id, nome, cognome, numero,
  ruolo).
- I flag `owner`/`editable` li calcola il **service** (`getDetails(id, viewerId, ...)`). Gli id restano nei
  DTO perché servono a costruire i link (`/coaches/{id}/edit`, `/teams/{teamId}/details`) e sono già nell'URL.
- Per un visitatore anonimo `@AuthenticationPrincipal` è `null`: `viewerId` va calcolato con un controllo prima di
  chiamare `getId()`.
- **Scartata** la regola "contatti del coach solo ai giocatori della sua squadra": richiedeva ruolo di chi guarda
  (un record `Viewer`), una query e un repository in più. Si potrà reintrodurre se serve.
- **Rischio indiretto ancora presente** dove si passano entità (lista partite: `match.referee`; liste giocatori):
  il template deve mostrare solo nomi.

**Contratto aggiornato col frontend** (si aggiunge alla tabella di 15.1):

| Pagina | Attributi del model |
|---|---|
| `coaches/detail` | `coach` (`CoachDetailsDTO`: `owner()` per il pulsante "Modifica"; data di nascita e contatti `null` quando non spettano) |
| `players/detail` | `player` (`PlayerDetailsDTO`, con `editable()`), `stats` |
| `teams/detail` | *previsto:* `team` (`TeamDetailsDTO`, con `editable()`), `roster`, `stats`, `matches` (vedi 16.6) |
| `referees/list`, `referees/form`, `referees/detail` | `referees`; `refereeForm`, `formAction`; `referee` (`RefereeDetailsDTO`) |
| `referee/matches` | `matches` |
| `referee/play` | `match` (`finished`, `homeScore`, `guestScore`, set), `currentSet` (`null` se non avviata), `scoreForm`. I form costruiscono l'URL da soli: avvio su `/matches/{id}/play`, chiusura su `/matches/{id}/sets/{currentSet.setNumber}/close` con campi `teamHomePoints` e `teamGuestPoints` |

### 16.4 DTO, repository e statistiche
- **Pacchetti:** `dto/forms`, `dto/stats` (`PlayerStatsDTO`, `TeamStatsDTO`, `GameSetDTO`), `dto/details`;
  `PlayerRosterDTO` in `dto/`.
- **`PerformanceService` e `PerformanceRepository` passati agli UUID** (convenzione 13.2): query su
  `p.player.id`, `p.gameSet.match.id`, `p.player.team.id`; il controller non carica più entità solo per passarle.
- **Trappola dei refactoring:** nelle `@Query` con `SELECT new` la classe del DTO va scritta con il package
  completo, perché gli `import` non valgono dentro la stringa. Spostando i DTO l'IDE aggiorna gli import ma non
  sempre le stringhe: `getTeamGlobalStats` puntava ancora a `dto.TeamStatsDTO` (avvio fallito). Dopo ogni
  spostamento di package va cercato il vecchio nome anche nelle stringhe. Alternativa: `@Imported` di Hibernate.
- Rosa ordinata per numero: `findByTeamIdOrderByNumberAsc`.
- **Limite noto delle statistiche di squadra — DECISO il 17/11: la squadra si salva nella `Performance` (vedi 17.2).** Le query usano
  `p.player.team`, cioè la squadra **attuale** del giocatore: chi cambia squadra porta con sé le prestazioni
  passate, e uno svincolato sparisce dalle statistiche di squadra. Soluzione: salvare la squadra dentro ogni
  `Performance` al momento dello scouting (cambio di schema). Alternativa: accettare il limite e motivarlo.

### 16.5 Parcheggiati
> **Aggiornato il 17/11/2026:** il cambio password (semplice, senza obbligo al primo accesso) è il prossimo passo, vedi **17.7**.

- **Password temporanea:** oggi `UUID.randomUUID().toString().substring(0,8)` (32 bit, solo esadecimale),
  duplicata in `PlayerService.save` e `RefereeService.save`. Proposta: un solo `generateTempPassword()` in
  `UserAccountService`, con `SecureRandom` e alfabeto senza caratteri ambigui (10 caratteri).
- **Cambio password obbligatorio al primo accesso:** campo `mustChangePassword` su Player e Referee (cambio di
  schema), esposto da `Account`/`UserAccount`/`AppUserDetails`; `AuthenticationSuccessHandler` verso
  `/account/password`; blocco delle altre pagine finché non cambiata; `UserAccountService.changePassword` che
  verifica la vecchia con `matches`.
- **`TempCredentials(username, password)`:** un solo attributo flash per ogni account creato, separato da
  `successMessage` (il toast sparisce e la password andrebbe persa). Un eventuale file `.txt` va generato **dal
  browser** (Blob dai valori già mostrati): mai scritto sul server né servito dopo, perché il server conserva solo
  l'hash.
- **Admin:** nessun `AdminService` (l'admin è un ruolo, non un aggregato: le sue azioni stanno nei service degli
  aggregati, protette da `hasRole("ADMIN")`). `AdminWebController` solo se servirà una pagina `/admin`.
- **Casi d'uso:** i PDF in `Grafici/.../1. Use Cases/` sono modelli vuoti (solo il testo di istruzioni): i casi
  d'uso, anche dell'admin, vanno scritti.

### 16.6 Verifica di `4d88a79`: punti aperti
1. **Sicurezza degli arbitri regredita.** La regola `/referees/**` ADMIN è tornata un elenco
   (`new`, `create`, `*/edit`, `*/update`), quindi `/referees/list` e `/referees/*/details` ricadono in
   `authenticated()`: qualunque utente loggato vede l'elenco e i dati completi degli arbitri. Correzione:
   `.requestMatchers("/referees/matches").hasRole("REFEREE")` **prima** di
   `.requestMatchers("/referees/**").hasRole("ADMIN")` (vince la prima regola che corrisponde).
2. **`TeamWebController.showTeamDetails` non collegato:** `TeamService.getDetails`, `PlayerService.getRoster` e
   `PerformanceService.getTeamStats(UUID)` esistono, ma il controller passa ancora l'entità `team` (il `TODO` è
   ancora lì).
3. **`PerformanceService`:** `PlayerService` iniettato ma non usato; `getPlayerSetPerformance` lancia ancora
   `EntityNotFoundException` (diventa un 500) invece di `ResourceNotFoundException`; manca
   `@Transactional(readOnly = true)` come negli altri service.
4. `//TODO: URL MAPPING PER REFEREE` ricomparso in `SecurityConfig`; `RefereeService.findOwnedBy` non usato.
5. Ancora aperti dalla sezione 15: file `DB.*` tracciati; link al vecchio stile in tre template
   (`teams/list.html:51`, `players/list.html:67`, `players/NoTeamList.html:46`); `Account` in `config/`;
   pulizie di `SecurityConfig`.

### 16.7 Prossimi passi
> **Aggiornato il 17/11/2026:** punti 1–3 fatti (lo scouting invia una sola volta invece di aggiornare). Vedi **17.8**.

1. Correggere 16.6, punti 1–3.
2. Decidere la squadra nella `Performance` (16.4).
3. **Scouting del coach:** `GET /matches/{id}/scout` (rosa della squadra del coach con `PlayerRosterDTO`; guardie
   nel service: la sua squadra gioca la partita, partita in corso) e `POST /matches/{id}/scout/sets/{n}` ("Fine
   set" in blocco: solo giocatori con almeno un'azione, tutti della squadra del coach; set esistente, anche già
   chiuso dall'arbitro; crea o aggiorna la `Performance` di ogni coppia giocatore-set, quindi ripremere non
   duplica). Le regole `COACH` su `/matches/*/scout/**` ci sono già.
4. Cambio password (16.5), test unitari, documento sull'uso dell'IA e sulle scelte progettuali (10.10).

---

## 17. Aggiornamento 17/11/2026 — da `4d88a79` a `b9244b9` (scouting)

> **Come è stato verificato:** lettura del codice da un clone aggiornato di `origin/provaDBMS` a ogni push
> (`f912463` *DB, pom.xml, begin scouting*, `5892acd` *Created saveSetScouting*, `1d4c91c` *Resolved issue
> with double send*, `7a9ca13` *MatchScoutWebController*, `1fc2ef9` *MatchDetails done and corrected
> repository*, `b9244b9` *Refractoring*). **Compilazione non provata**, come per le sezioni 15 e 16. Le ultime
> correzioni di 17.6 sono state fatte in locale e vanno verificate al prossimo push.
>
> **Questa sezione prevale sulle precedenti** dove c'è contrasto (12.3, 12.5, 16.4, 16.5, 16.7).

### 17.1 Punti di 16.6 risolti e pulizie
- **Sicurezza degli arbitri:** `.requestMatchers("/referees/matches").hasRole("REFEREE")` **prima** di
  `.requestMatchers("/referees/**").hasRole("ADMIN")`: lista, form e dettagli degli arbitri sono di nuovo solo
  dell'admin.
- **Dettaglio squadra collegato:** `team` (`TeamDetailsDTO`), `roster` (`PlayerService.getRoster`) e `stats`
  (`PerformanceService.getTeamStats(UUID)`). Le partite della squadra non sono state aggiunte.
- **`PerformanceService`:** `@Transactional(readOnly = true)` sulla classe; `getPlayerSetPerformance` lancia
  `ResourceNotFoundException`; `PlayerService`, `MatchService` e `CoachService` ora usati dallo scouting.
- **Pulizie:** `Account` spostato in `model/` (import aggiornati); campo inutilizzato e `TODO` tolti da
  `SecurityConfig`; colonne di `Address` con `@Column(nullable = false)` (Hibernate con `ddl-auto=update`
  applica il vincolo solo alle tabelle **create** dopo la modifica: un database precedente va rigenerato).
- **`pom.xml`:** Spring Boot **3.5.16**, ultima versione gratuita della serie 3.5 (25/06/2026; il supporto open
  source della 3.5 è terminato il 30/06/2026, quindi qualche avviso CVE resterà). **Java 25** (LTS; Spring Boot
  3.5.16 è dichiarato compatibile fino a Java 25 incluso): **tutto il gruppo deve avere il JDK 25**. Tolti
  `hibernate-community-dialects` e `spring-boot-starter-jdbc` (già incluso in `data-jpa`). Maven non prende
  mai "l'ultima versione": le versioni le fissa il parent, per avere build riproducibili.
- **Scelte da citare in relazione:** **H2** mantenuto (supportato da Spring Boot senza configurazione, console
  integrata; SQLite richiederebbe un dialetto esterno, ha un `ALTER TABLE` limitato che si scontra con
  `ddl-auto=update` e non ha un tipo UUID). **Spring Boot 4** non adottato a metà progetto: le sue novità
  (API versioning, client HTTP, AOT, Jackson 3, Hibernate 7…) non servono a un'applicazione MVC con Thymeleaf,
  e la migrazione porterebbe solo rischio; resta come lavoro futuro.

### 17.2 La squadra dentro `Performance` — DECISO e APPLICATO (supera il limite di 16.4)
- Nuovo campo `team` (`@ManyToOne(optional = false)`, colonna `team_id` non nulla), fissato al momento dello
  scouting: è la squadra del coach che invia il set.
- **Motivazione:** non è un dato ridondante ma un **fatto storico** ("ha giocato quel set per quella squadra").
  La squadra attuale del giocatore è un'altra informazione e cambia nel tempo; senza questo campo un
  trasferimento spostava le prestazioni passate nella nuova squadra, e uno svincolato spariva dalle statistiche
  di squadra.
- Query di squadra (`getTeamMatchStats`, `getBothTeamsStatsForMatch`, `getTeamGlobalStats`) su `p.team.id`;
  `PerformanceSpecifications.forTeam` su `root.get("team")`. Le query dei giocatori non cambiano.

### 17.3 `Performance` immutabile
- Costruttore `Performance(Player, GameSet, Team, ScoutRowDTO)`: fissa giocatore, set e squadra, crea sempre la
  chiave (`PerformanceId`) e imposta i 13 contatori con un metodo `private setCounters`. Restano solo i getter.
- Tolti i metodi `add...()` (pensati per un conteggio sul server azione per azione, mentre il conteggio avviene
  nel browser), i 13 setter dei contatori e `setPlayer`/`setGameSet` (cambiarli renderebbe l'oggetto incoerente
  con la propria chiave, che `@MapsId` ricava da quelle relazioni).
- Hibernate non ha bisogno dei setter (annotazioni sui campi, accesso diretto); serve solo il costruttore vuoto
  `protected`.

### 17.4 Scouting del coach
- **DTO (`dto/scouting`):**
  - `ScoutRowDTO`: `@NotNull UUID playerId` e i 13 contatori `@PositiveOrZero int`; `isEmpty()`;
    `zero(playerId)` (una riga a zero legata al giocatore);
  - `ScoutSetFormDTO(@Valid @NotNull List<ScoutRowDTO> rows)` con `initRoster(roster)`: una riga a zero per
    ogni giocatore della rosa;
  - `ScoutPageDTO`: id partita, nomi delle due squadre, squadra del coach, numero del set in corso,
    `alreadySent`, rosa (`List<PlayerRosterDTO>`).
- **`PerformanceService`:**
  - `coachTeamIn(match, coachId)` (privato, comune a pagina e invio): coach senza squadra →
    `BusinessRuleException`; squadra che non gioca la partita → `AccessDeniedException` (403). Una prima versione
    usava `||` invece di `&&` e rifiutava **tutti** i coach;
  - `getScoutPage(matchId, coachId)`: partita avviata (altrimenti `BusinessRuleException`), `alreadySent` per il
    set in corso, rosa della squadra del coach;
  - `saveSetScouting(matchId, coachId, setNumber, form)` (`@Transactional`): il set deve esistere (anche già
    chiuso dall'arbitro); **invio una sola volta** (`existsByTeamIdAndGameSetId` → "già inviato"); righe a zero
    ignorate; giocatore ripetuto nel batch rifiutato (`HashSet`); ogni giocatore verificato con `findOwnedBy`.
    È atomico: o tutte le righe o nessuna, quindi non esiste uno stato "salvato a metà" da ripulire.
- **`MatchScoutWebController` su `/matches/{matchId}/scout`:**
  - `GET` (percorso vuoto, senza slash finale): view `scout/matchScouting`, attributi `scout`, `scoutForm`
    (preallocato con una riga per giocatore) e `formAction` (set in corso **al momento dell'apertura**);
  - `POST /sets/{setNumber}`: `@Valid` + `BindingResult`; in caso di errore la pagina viene rimostrata con il form
    ricevuto e lo stesso `formAction` (i contatori non vanno persi e un reinvio non finisce sul set successivo se
    nel frattempo l'arbitro ha chiuso quello corrente); in caso di successo flash e redirect al `GET`.
  - Sicurezza: `/matches/*/scout/**` per `COACH`, già presente (copre anche il percorso senza segmenti finali).
- **Decisioni:**
  - **Contatori nel browser:** una richiesta per set invece di una per azione, nessuna attesa sul server durante
    il gioco, resistente a una rete instabile. Rischio: ricaricando la pagina a metà set i contatori si perdono
    (difesa lato frontend con `localStorage`); nessuna statistica "in diretta".
  - **Il "Fine set" del coach è indipendente dal "Chiudi set" dell'arbitro:** i contatori esistono solo nel
    browser del coach; il numero del set viaggia nell'URL, quindi l'invio vale anche se l'arbitro ha già chiuso il
    set (caso tipico a fine set). Un invio automatico alla chiusura dell'arbitro richiederebbe notifiche in tempo
    reale (WebSocket o polling): escluso.
  - **Invio una sola volta, non sostituzione.** Valutate tre strade per il reinvio: sostituzione (cancella e
    reinserisce, con una `@Modifying` per non incappare nell'ordine di flush di Hibernate, che esegue gli
    inserimenti prima delle cancellazioni), aggiornamento (lascerebbe righe vecchie di giocatori tolti), rifiuto.
    Scelto il **rifiuto**: più semplice e coerente con i dati definitivi.
  - **Dati definitivi (decisione di gruppo del 15/11):** né i set chiusi né le statistiche inviate si correggono,
    nemmeno da parte dell'admin. Motivo: la conferma prima di chiudere e prima di inviare rende gli errori rari;
    una correzione completa coinvolgerebbe set successivi, esito della partita e statistiche già registrate, e
    richiederebbe altri form per l'admin. Da dichiarare in relazione come limite noto.
  - **Doppia guardia:** nell'interfaccia (`alreadySent`, popup di conferma, pulsante disabilitato dopo la
    conferma) per evitare errori e lavoro inutile; nel service (`existsBy...`) come garanzia, perché
    l'interfaccia si può aggirare.

### 17.5 Dettaglio partita e visibilità delle statistiche
- **`MatchDetailsDTO`** (via `MatchService.getDetails(matchId, viewerId)`): id e nomi delle due squadre, nome e
  cognome dell'arbitro (senza contatti), indirizzo, data e ora, set vinti, `started`, `finished`, set chiusi
  (`SetDetailsDTO(setNumber, teamHomePoints, teamGuestPoints)`) e `canScout`. I dati della partita sono pubblici;
  il DTO serve a non far raggiungere al template, tramite le relazioni, i contatti di arbitro e coach.
- **`started`** = la partita ha un set (avviata dall'arbitro), non "l'orario è passato".
- **`canScout` (punto d'ingresso dello scouting):** partita avviata, chi guarda è il coach di una delle due
  squadre (controlli sui coach mancanti), e non vale "partita finita con l'ultimo set già inviato dalla sua
  squadra". Il coach può quindi inviare l'ultimo set anche dopo la chiusura della partita. `MatchService` usa
  `PerformanceRepository` e non `PerformanceService`, che dipende già da `MatchService` (ciclo; eccezione di 13.3).
  Il pulsante verso `/matches/{id}/scout` lo aggiunge il frontend quando `match.canScout()` è vero.
- **Statistiche visibili solo a fine partita (decisione):**
  - nel dettaglio partita `homeStats` e `guestStats` (`getTeamMatchStats` per ciascuna squadra) solo se
    `finished`; due attributi invece della lista di `getBothTeamMatchStats`, che non direbbe quale squadra è
    quale e mancherebbe di chi non ha inviato nulla;
  - nelle query globali (`getPlayerCareerStats`, `getTeamGlobalStats`) la condizione
    `(p.gameSet.match.homeScore = 3 OR p.gameSet.match.guestScore = 3)`, **tra parentesi**: senza, `AND` lega più
    forte di `OR` e la query restituiva prestazioni di altri giocatori (stesso errore di 15.3, ripresentato e
    corretto);
  - il **punteggio** resta visibile a tutti durante la partita (risultato in diretta); a partita finita le
    statistiche sono pubbliche per tutti, coerente con il prototipo (14).
- **`Address` sempre presente:** la regola sta alla creazione (`TeamFormDTO` con `@NotNull @Valid` e
  `AddressFormDTO` con campi `@NotBlank`; `Match` copia l'indirizzo della squadra di casa). Non va controllata
  nello scouting: se la regola regge non scatta mai, e se un dato sbagliato entrasse lo stesso bloccare lo
  scouting non lo correggerebbe.

**Contratto aggiornato col frontend** (si aggiunge alle tabelle di 15.1 e 16.3):

| Pagina | Attributi del model |
|---|---|
| `teams/detail` | `team` (`TeamDetailsDTO`, con `editable()`), `roster`, `stats` |
| `matches/detail` | `match` (`MatchDetailsDTO`, con `canScout()` per il pulsante dello scouting); `homeStats` e `guestStats` solo se `match.finished()` (altrimenti "statistiche disponibili a fine partita") |
| `scout/matchScouting` | `scout` (`ScoutPageDTO`; se `alreadySent()` mostrare "già inviato, in attesa che l'arbitro chiuda il set"), `scoutForm`, `formAction`. Il form scorre `*{rows}` con l'indice (stesso ordine di `scout.roster()`); per ogni riga `playerId` nascosto e 13 contatori aggiornati dal JavaScript, tutti inviati anche a 0; popup di conferma e pulsante disabilitato **dopo** la conferma; il numero del set resta quello dell'apertura (non ricaricare a metà set; contatori anche in `localStorage`) |

### 17.6 Verifica di `b9244b9`: punti segnalati (corretti in locale, da verificare)
> **Verificato il 19/11/2026:** tutti risolti, file `DB.*` compresi. Vedi **18.1**.

1. `SetDetailsDTO` costruito con gli argomenti nell'ordine sbagliato (punti di casa al posto del numero del set):
   compila perché sono tre `int`, ma i set arrivano scambiati.
2. Variabile `isAddress` rimasta inutilizzata in `getDetails`.
3. Costruttore vuoto superfluo in `SecurityConfig` e import di `AppUserDetailsService` non più usato.
4. File `DB.*` ancora tracciati (Pietro li toglie a parte).

### 17.7 Cambio password — prossimo passo (lo implementa Pietro)
> **APPLICATO il 19/11/2026:** vedi **18.2**.

Spring Security non offre una funzione pronta per un modello utente proprio come questo (i `UserDetailsManager`
con `changePassword` valgono per i suoi archivi utenti predefiniti), quindi è un caso d'uso da scrivere. Schema
concordato:
- rotta `GET`/`POST /account/password` per qualunque utente autenticato (già coperta da
  `anyRequest().authenticated()`);
- DTO con password attuale, nuova e conferma (`@NotBlank`, lunghezza minima come in `CoachFormDTO`); la conferma
  si controlla nel controller (`rejectValue`), come in registrazione;
- in `UserAccountService` un metodo che trovi l'**entità** dell'utente loggato (non il record `UserAccount`,
  che non ha setter e non è gestito da JPA) restituendola come `Account`: è il caso d'uso per cui l'interfaccia
  esiste (13.13);
- metodo `@Transactional` che verifica la password attuale con `passwordEncoder.matches` (mai `equals`), rifiuta
  una nuova uguale alla vecchia, cifra la nuova e la imposta con `setPassword` (l'entità gestita viene salvata al
  commit);
- `mustChangePassword` al primo accesso resta facoltativo (16.5).

### 17.8 Prossimi passi
1. Push delle correzioni di 17.6 e verifica.
2. Cambio password (17.7).
3. **Test:** regola di fine set (`GameSet.isFinished`), `closeCurrentSet`, sovrapposizioni di partite, controlli di
   appartenenza, invio dello scouting (doppio invio, giocatore ripetuto, giocatore di un'altra squadra, squadra
   che non gioca), statistiche visibili solo a partita finita. Con `@SpringBootTest`/`@DataJpaTest` su H2 non
   servono i template; i test con `MockMvc` invece richiedono che i template esistano.
4. **`DataSeeder`:** arbitro in un blocco indipendente; almeno una partita giocata con set e prestazioni, così le
   pagine delle statistiche non sono vuote all'esame.
5. Prova completa in locale insieme al frontend (registrazione, squadra, giocatori, partita, arbitro, scouting,
   statistiche).
6. Documentazione: casi d'uso (i PDF sono vuoti), scelte progettuali (in gran parte già in questo registro),
   registro dell'uso dell'IA (10.10).

---

## 18. Aggiornamento 19/11/2026 — da `b9244b9` a `c244521` (cambio password, inizio dei test)

> **Come è stato verificato:** lettura del codice da un clone aggiornato di `origin/provaDBMS` (`005ff62` *change
> password*, `0bf840c` *last fix*, `c525d23` e `59d1447` *Removed old file*, `c244521` *starting testing*).
> `master` contiene ora `provaDBMS` fino a `59d1447` (merge `80efcc9`, 19/11). **Compilazione non provata**.
>
> **Questa sezione prevale sulle precedenti** dove c'è contrasto (15.9, 17.6, 17.7, 17.8).

### 18.1 Punti di 17.6 verificati
- `SetDetailsDTO` riordinato come `(teamHomePoints, teamGuestPoints, setNumber)`, coerente con la costruzione in
  `MatchService.getDetails`: i set non arrivano più scambiati.
- Tolti `isAddress` da `getDetails`, il costruttore vuoto e l'import di `AppUserDetailsService` da `SecurityConfig`.
- **File `DB.*` tolti dal repository** e aggiunti al `.gitignore` (chiude 15.9).

### 18.2 Cambio password — APPLICATO (chiude 17.7)
- **`AccountWebController` su `/account`:** `GET` e `POST /account/changepassword`, view
  `account/change_password`, attributi `changePasswordForm` e `formAction`. L'identità arriva **solo** dal
  principal (`@AuthenticationPrincipal`, usato nel `POST`), mai da un campo del form o dall'URL. Errori come
  `BusinessRuleException` nel solito `catch` con `br.reject`; successo con flash e redirect a `/home`. Coperto da
  `anyRequest().authenticated()`.
- **Perché un controller a sé:** il cambio password vale per tutti e quattro i ruoli; in un controller di ruolo
  andrebbe ripetuto quattro volte. Il controller generico usa il service generico, `UserAccountService`.
- **`ChangePasswordFormDTO(oldPassword, newPassword, repeatNewPassword)`**, tutti `@NotBlank`, la nuova con
  `@Size(min = 6)` come in `CoachFormDTO`.
- **`UserAccountService`** (ora con `PasswordEncoder` iniettato):
  - `findAccountById(UUID)`: prova i quattro repository in sequenza (`Optional.or`, con
    `.map(Account.class::cast)` per uniformare i tipi) e restituisce l'**entità** come `Account`, oppure
    `ResourceNotFoundException`. Non serve il ruolo: gli UUID sono casuali (122 bit), quindi un id non può
    comparire in due tabelle; il ruolo sarebbe solo una scorciatoia per fare una query invece di quattro. È il caso
    d'uso che giustifica l'interfaccia `Account` (13.13): il record `UserAccount` non ha setter e non è gestito da
    JPA;
  - `changePassword(id, attuale, nuova, ripetuta)` (`@Transactional`), nell'ordine: conferma uguale alla nuova (il
    controllo più economico, senza database) → caricamento dell'account → password attuale verificata con
    `matches` (mai `equals`: nel database c'è l'hash) → nuova diversa dalla vecchia (`matches`) → `encode` **dopo**
    i controlli (BCrypt è lento di proposito, 13.4) → `setPassword`, salvata al commit perché l'entità è gestita.
- **Bug trovato e corretto (`0bf840c`):** il controllo "nuova uguale alla vecchia" aveva un `!` di troppo e
  rifiutava **ogni** cambio valido, lasciando passare solo la stessa password.
- **Scelta:** il confronto con la conferma sta nel service ed è un errore globale (coerente con gli altri form),
  invece del `rejectValue` nel controller usato nella registrazione del coach.
- **Ciclo fra bean evitato:** il `PasswordEncoder` è definito in `SecurityConfig`. Con il vecchio campo
  `AppUserDetailsService` dentro `SecurityConfig` si sarebbe formato il ciclo `SecurityConfig` →
  `AppUserDetailsService` → `UserAccountService` → `PasswordEncoder` → `SecurityConfig`, che Spring Boot rifiuta
  all'avvio. Toglierlo (era inutilizzato) l'ha evitato: **non reintrodurre dipendenze in `SecurityConfig`**, oppure
  spostare il `PasswordEncoder` in una classe di configurazione separata.
- Dopo il cambio la sessione resta valida (nessun logout forzato). Restano facoltativi: cambio obbligatorio al primo
  accesso (16.5), controllo delle password compromesse e indirizzo standard `/.well-known/change-password`.

### 18.3 Test — impostazione decisa
- **Quando:** i test del backend **subito**, perché non dipendono dal frontend e trovano gli errori prima
  dell'integrazione. Esempi di questo periodo che un test avrebbe segnalato: l'`||` nello scouting (17.4), il `!` nel
  cambio password (18.2), le parentesi nelle query (15.3, 17.5), i set scambiati (17.6). I test dei controller con
  `MockMvc` dopo i template (le rotte che mostrano una pagina falliscono finché il template non esiste); alla fine
  una prova completa a mano insieme al frontend.
- **Strumenti:** `spring-boot-starter-test` (già nel `pom.xml`, `scope` `test`) include JUnit 5, AssertJ, Mockito e
  Spring Test. Per i controller con utenti loggati servirà `spring-security-test` (`@WithMockUser`).
- **Cosa testare:** ogni punto con logica:
  - **model** (Java puro, senza Spring): `GameSet.isFinished`, `Match.start`, `closeCurrentSet`,
    `recountSetsWon`;
  - **service:** sovrapposizioni di partite, controlli di appartenenza, finestra di avvio, scouting (doppio invio,
    giocatore ripetuto o di un'altra squadra, squadra che non gioca), cambio password;
  - **query scritte a mano:** statistiche solo a partita finita, sovrapposizione delle squadre.
  Non servono test per getter, setter, record DTO e metodi che delegano al repository.
- **Come:** per ogni regola tre tipi di caso: il caso normale che deve funzionare, i casi al confine (25-24 non
  chiude, 26-24 sì; una partita esattamente 3 ore dopo per lo stesso arbitro è ammessa, 2 ore e 59 no) e i casi da
  rifiutare (30-10, secondo invio dello stesso set).
- **Dove:** `src/test/java`, nello stesso package della classe provata; si eseguono da IntelliJ o con
  `./mvnw test`.
- **Aggiornato il 26/11/2026:** i test del model sono scritti e la strategia per i service è precisata (**19.1, 19.3**).
- **Nota su `c244521`:** `GameSetTest` è ancora un segnaposto con `@SpringBootTest` e `contextLoads()`. Per i test
  del model `@SpringBootTest` non serve (avvierebbe tutta l'applicazione e il database, rendendoli lenti);
  `contextLoads` è il test di avvio generale e sta nella classe di test dell'applicazione.

### 18.4 Branch e integrazione col frontend
- I test stanno sullo stesso branch del codice che provano: devono girare a ogni modifica del backend.
- **`master` contiene il backend completo** (merge del 19/11): è il punto stabile da cui ripartire. Consigliato un
  tag (es. `backend-v1`).
- **Integrazione:** unire `front-end` su un branch di integrazione (o su `master`) e risolvere i conflitti una volta
  sola. Saranno soprattutto sui template: in `provaDBMS` ci sono ancora le vecchie pagine di `players` e `teams`
  con i link al vecchio stile degli URL (15.6). Prima dell'unione va sostituito con questo registro unificato (26/11) il vecchio `MODIFICHE.md` di
  `front-end_try`. Da lì si lavora sul branch unito, con i test.

### 18.5 Prossimi passi
1. **Test:** prima il model, poi i service e le query (18.3). *Aggiornato il 26/11/2026: model fatto, service in corso, vedi **19.6**.*
2. **`DataSeeder`:** arbitro in un blocco indipendente; almeno una partita giocata con set e prestazioni.
3. **Integrazione col frontend** (18.4), poi test dei controller con `MockMvc` e prova completa a mano.
4. **Documentazione:** casi d'uso (i PDF sono vuoti), scelte progettuali (in gran parte in questo registro),
   registro dell'uso dell'IA (10.10).

---

## 19. Aggiornamento 26/11/2026 — test del backend (da `c244521`)

> **Come è stato verificato:** **non da GitHub**: dal codice e dagli esiti che Pietro ha incollato in chat durante la
> scrittura dei test (non c'è ancora un push con i test). Quello che segue è quindi *coerente alla lettura e a
> quanto riferito da lui*, non verificato su un clone. **Compilazione e test non eseguiti da me.**
>
> **Questa sezione prevale sulle precedenti** dove c'è contrasto (16.2, 18.3, 18.5).

### 19.1 Test del model — scritti da Pietro
- **Classi** (`src/test/java/.../model/`):
  - `GameSetTest`: solo `GameSet` creati a mano, con punti impostati. Casi al confine (25-24 non finito, 26-24 sì,
    26-27 no, 26-28 sì; quinto set: 14-15 e 16-15 no, 17-15 sì, 15-13 sì, 25-13 no), punteggi che non chiudono il
    set (25-25, 30-10) e una tabella `@ParameterizedTest` + `@CsvSource` per le vittorie (anche degli ospiti: 13-25,
    12-15 al quinto);
  - `MatchTest`: il flusso con `closeCurrentSet`: partita finita dopo tre set vinti, non finita dopo 2-1, 2-2 e quinto
    set a 17-15, vincitore giusto per casa e ospiti, `getWinner()` su partita non finita → `BusinessRuleException`,
    punti assegnati alla squadra giusta, apertura del set successivo, rifiuto di `26-14` (primo set) e `18-14`
    (quinto), rifiuto su partita non avviata, `start()` due volte, set chiuso dopo la fine;
  - `TestData` (metodi **statici**, package di test): `newMatch()`, `startedMatch()`, `assignId(...)`,
    `coachNoTeam()`, `coachWithTeam()`. Contiene solo dati, mai `when(...)` (i mock stanno nella classe di test).
- **Metodo:** per ogni regola il caso normale, i casi al confine e quelli da rifiutare; **un test per regola**
  (quando uno fallisce il nome dice già cosa si è rotto). Per le eccezioni `assertThatThrownBy(() -> ...)`: la lambda
  serve perché il codice deve girare **dentro** il `try/catch` di AssertJ; scritto prima come `try/catch` con
  `println` il test passava anche senza eccezione. Dopo ogni rifiuto si verifica che **lo stato non sia cambiato**
  (set corrente, punteggio della partita, punti del set). Per le squadre `isSameAs`, non `isEqualTo`.
- **Perché `GameSetTest` e `MatchTest` sono separati:** `GameSet.isFinished()` dipende solo dal numero del set e dai
  due punteggi (la partita nel costruttore serve solo a crearlo); `Match` decide quale set è corrente, la sequenza e
  la fine. Se `GameSetTest` fallisce la regola dei punti è rotta; se passa e fallisce `MatchTest`, il problema è nel
  flusso. **Non si apre `Match` ad accettare set esterni** per comodità dei test: ne indebolirebbe le invarianti
  (numerazione, ricalcolo, un solo set corrente) e obbligherebbe a proteggerle altrove.
- **Bug trovato dai test e corretto in `Match.closeCurrentSet`:** scriveva i punti sul set **prima** di validarli,
  quindi dopo un rifiuto (es. `26-14`) il set restava con i punti non validi. Ora salva i valori precedenti e li
  **ripristina** prima di lanciare l'eccezione. Effetto pratico limitato (il service è transazionale e `getDetails`
  mostra solo i set per cui `isFinished()` è vero) ma lo stato in memoria era incoerente; chiude il dubbio di 16.2
  ("dopo il rollback l'oggetto in memoria può contenere i punti rifiutati"). Alternativa futura: un metodo che
  valida **prima** di scrivere, senza modificare nulla.
- `Match.getWinner()` ora lancia `BusinessRuleException` se la partita non è finita (coperto da un test).

### 19.2 Pulizia di `GameSet` — decisa, da verificare al prossimo push
- Da togliere: **`getDisplayName()`** (ricavabile dai DTO; `toString()` va riscritto in modo semplice, es. `"Set " +
  setNumber`, senza toccare le squadre: fuori dalla transazione una relazione lazy darebbe
  `LazyInitializationException`) e **`getLeading()`** (aveva senso solo con il set gestito in diretta).
- Probabilmente da togliere anche `getTotalPoints()`, `addTeamHomePoints()`, `addTeamGuestPoints()`, `setMatch`,
  `setSetNumber`: **prima** `Alt+F7` in IntelliJ e `git grep -E "leading|totalPoints|displayName"` sui branch
  `front-end` e `front-end_try` (le espressioni Thymeleaf usano il nome della proprietà e il compilatore non le
  vede). `setTeamHomePoints`/`setTeamGuestPoints` restano (li usa `closeCurrentSet` e i test).
- Pietro ha confermato la rimozione di `getDisplayName`; il resto non è confermato.

### 19.3 Test dei service — strategia
- **Mockito** per le regole dei service (`@ExtendWith(MockitoExtension.class)`, `@Mock` sulle dipendenze,
  `@InjectMocks` sul service); `when(...).thenReturn(...)` per dire cosa risponde ogni mock, `verify(...)` per
  controllare cosa è stato salvato. Millisecondi per test, nessun database.
- **`@SpringBootTest` non per tutto:** avvia l'intera applicazione (lento) e, con l'H2 su file di
  `application.properties`, userebbe il database di sviluppo. Se serve: profilo `test`
  (`src/test/resources/application-test.properties`, H2 in memoria `jdbc:h2:mem:...`, `ddl-auto=create-drop`),
  `@ActiveProfiles("test")`, `@Transactional` sulla classe per il rollback e `@Profile("!test")` sul `DataSeeder`.
  Per le **query scritte a mano** si usa `@DataJpaTest` (solo la parte JPA, più veloce); `@SpringBootTest` resta per
  `contextLoads`. Nessun mock prova le query: statistiche solo a partita finita e sovrapposizioni vanno su H2.
- **Che cosa si testa:** solo dove c'è logica (un `if` che lancia, un calcolo): `PerformanceService`
  (`saveSetScouting`, `getScoutPage`), `MatchService` (finestra di avvio, `closeSet`, `delete`, sovrapposizioni,
  `getDetails`/`canScout`), `UserAccountService.changePassword`, i `findOwnedBy`, i controlli di unicità. Non le
  deleghe al repository, i getter, i record DTO, né i metodi delle statistiche (con Mockito proverebbero il finto).
- **I mock non cercano niente:** senza `when(...)` rispondono con il valore predefinito (`null`, `false`, vuoto,
  `Optional.empty()`). Un test può passare **per il motivo sbagliato**: `coachNotHavingTeam` passava perché
  `coachService` rispondeva `null`, non perché il coach non avesse una squadra. Difese: stubbare ciò che il service
  chiama davvero (qui **`coachService.getCoachTeam(coachId)`**, non `findById`); `UnnecessaryStubbingException` di
  Mockito (modalità severa) segnala gli stub mai usati; **falsificare la condizione** e controllare che il test
  diventi rosso.
- **`PerformanceServiceTest` iniziato:** `coachNotHavingTeam` (stub su `matchService.findById` e
  `coachService.getCoachTeam` → `null`; messaggio "Non hai ancora una squadra assegnata") e `coachHavingWrongTeam`
  (squadra che non gioca la partita: l'eccezione giusta è **`AccessDeniedException`**, non `BusinessRuleException`;
  l'aspettativa va ancora corretta).
- **Id nei test:** le entità ricevono l'id da JPA **al salvataggio**, quindi con `new` l'id è `null` e
  `t.getId().equals(...)` in `coachTeamIn` darebbe `NullPointerException`. Si assegna con
  `ReflectionTestUtils.setField(entity, "id", UUID.randomUUID())` (`TestData.assignId`), senza toccare il codice di
  produzione (niente setter dell'id; generarlo nel costruttore cambierebbe come Spring Data distingue un oggetto
  nuovo da uno salvato).
- **Il tempo:** la finestra di avvio usa l'ora corrente; nei test si dà alla partita un orario relativo con
  margine (adesso − 30 min valido, + 2 h troppo presto, − 2 h troppo tardi). Il confine esatto richiederebbe un
  `Clock` iniettato nel service (modifica piccola, da decidere).

### 19.4 Avvisi di Mockito/JDK
- Mockito 5 si carica da solo come agente Java e le JDK recenti lo segnalano ("self-attaching ... will no longer
  work in future releases"). Non è un errore. Correzione consigliata nel `pom.xml` (ricetta della documentazione di
  Mockito): `maven-dependency-plugin` con goal `properties` e, in `maven-surefire-plugin`,
  `<argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine>`; l'avviso residuo
  "Sharing is only supported for boot loader classes because bootstrap classpath has been appended" è la cache CDS
  della JVM e si toglie con `-Xshare:off` nello stesso `argLine`. Da IntelliJ la riga di surefire non vale: il
  messaggio può restare (innocuo) o si aggiunge `-XX:+EnableDynamicAgentLoading` alle VM options del modello di
  esecuzione. Non confermato come applicato.

### 19.5 Flusso dello scouting — chiarimento (nessun cambio di codice)
- **`GET`:** il backend costruisce la rosa (`initRoster`: una `ScoutRowDTO.zero(playerId)` per giocatore) e la
  passa al template. **Thymeleaf** scrive la pagina con campi dai nomi indicizzati (`rows[i].playerId`,
  `rows[i].servePoint`...; elenco esatto in 19.7). Il **browser** invia un solo `POST` form-urlencoded con tutti i campi. **Spring** ricostruisce
  da sé `ScoutSetFormDTO` e le sue righe (data binding dei record tramite costruttore; conversione dei tipi,
  validazione, errori nel `BindingResult`); l'oggetto del `POST` non è quello del `GET`. Il frontend non crea né riempie
  `ScoutRowDTO`; il `playerId` va rimandato (campo nascosto). I **nomi dei campi sono il contratto**: se sbagliano,
  il campo resta a 0. `ScoutPageDTO` va solo dal backend alla pagina.
- **Un set alla volta, non a fine partita:** `POST /matches/{id}/scout/sets/{setNumber}`.
- **Il browser può mandare qualsiasi `playerId`:** per questo `saveSetScouting` ricontrolla ogni giocatore con
  `findOwnedBy` (caso da testare).
- **Perché un invio per set e non uno per azione:** un `POST` per azione sarebbero centinaia di richieste per set,
  una transazione ciascuna, con problemi di ordine, perdita e concorrenza; l'invio unico è atomico e applica le
  regole una volta. Costo: i numeri vivono solo nel browser fino all'invio (`localStorage` e popup di conferma).
- **Da verificare col frontend:** che `th:field` legga le proprietà dei record; altrimenti `name`/`value` scritti a
  mano (il binding in ingresso funziona uguale).

### 19.6 Prossimi passi
1. **Completare `PerformanceServiceTest`:** `coachHavingWrongTeam` (`AccessDeniedException`), coach con la squadra di
   casa e partita non avviata, `alreadySent` vero/falso; `saveSetScouting`: caso valido (`verify(..., times(N))`),
   secondo invio, giocatore ripetuto, giocatore di un'altra squadra, coach senza squadra, squadra che non gioca,
   set inesistente.
2. `MatchServiceTest` (finestra di avvio, `closeSet`, `delete`, sovrapposizioni, `getDetails`), poi
   `UserAccountService.changePassword` e i `findOwnedBy`.
3. Query con `@DataJpaTest` e `contextLoads` con profilo `test` (e `@Profile("!test")` sul `DataSeeder`).
4. Pulizia di `GameSet` (19.2), configurazione di surefire (19.4), valutare un `Clock` iniettato.
5. **Push dei test e verifica** su clone; poi restano `DataSeeder`, integrazione col frontend e documentazione (18.5).

### 19.7 Contratto HTTP dello scouting — riepilogo per il frontend (26/11/2026)
Verificato sul codice di `front-end_try` @ `75c726b` (uguale a `origin`). **Nessun passaggio a REST/JSON:** form
classico Thymeleaf, `application/x-www-form-urlencoded`, risposta in redirect (PRG). CSRF attivo: il form deve
includere il token (con `th:action` Thymeleaf lo aggiunge da solo).

| Metodo + URL | Ruolo | Ingresso | Uscita |
|---|---|---|---|
| `GET /matches/{matchId}/scout` | COACH | — | view `scout/matchScouting`; `scout` (`ScoutPageDTO`), `scoutForm` (una riga a zero per giocatore), `formAction` |
| `POST /matches/{matchId}/scout/sets/{setNumber}` | COACH | `scoutForm` → `ScoutSetFormDTO(rows)` | successo: flash `successMessage` + redirect al `GET`; errore: stessa view con `BindingResult` |

`matchId` e `setNumber` viaggiano **nell'URL** (usare `formAction`, che congela il set dell'apertura). Campi
del body, per ogni riga `i` nello stesso ordine di `scout.roster()`, **tutti inviati anche a 0**:
```
rows[i].playerId                                   (nascosto)
rows[i].attackPoint  rows[i].attackInPlay  rows[i].attackError
rows[i].servePoint   rows[i].serveInPlay   rows[i].serveError
rows[i].blockPoint   rows[i].blockInPlay   rows[i].blockError
rows[i].receiveGood  rows[i].receiveError
rows[i].digGood      rows[i].digError
```
Regole lato server da riflettere nell'interfaccia: reinvio dello stesso set rifiutato ("Il risultato è già stato
inviato") → usare `scout.alreadySent()` per disabilitare "Fine set"; contatori `@PositiveOrZero`; righe a zero
scartate; giocatore ripetuto o di un'altra squadra rifiutato; partita non avviata → errore. Mappatura con il
prototipo del campo (14): ATT/MUR/BAT = `Point`/`InPlay`/`Error`, RIC/DIF = `Good`/`Error`.

## 20. Frontend — template veri (dal 26/11/2026, branch `front-end_try`)

> Lavoro della chat frontend (Pietro). Si procede **una pagina alla volta**, con il design del prototipo (14) e il
> contratto di 15.1 / 16.3 / 17.5 / 19.7. **Nessuna libreria esterna** (niente Bootstrap): un solo `style.css`.
> **Verifica:** né il computer di Pietro (Java 11) né l'ambiente di Claude raggiungono Maven Central, quindi i
> template sono controllati **alla lettura** e con un'anteprima statica del CSS; la prova vera è
> `./mvnw spring-boot:run` in locale.

#### 20.1 Fondamenta — fatto
- **`static/css/style.css` riscritto** col sistema del prototipo (token colore, Barlow, accenti Mikasa, card,
  bottoni, filtri, pill di stato, righe cliccabili). Le **classi storiche restano valide** (`.btn.secondary`,
  `.btn.small`, `form.stack`, `.filters .fg`, `.alert.*`, `dl.info`, `.home-links`), così le pagine di squadre e
  giocatori non ancora rifatte non si rompono.
- **`fragments/layout.html`:** `head(pageTitle)` invariato; `navbar` con voci pubbliche (Partite, Squadre,
  Giocatori), voci per ruolo (`REFEREE` → *Le mie partite*, `ADMIN` → *Arbitri*), etichetta del ruolo, link al
  cambio password, voce attiva evidenziata via JS dal percorso; nuovo frammento **`flash`** che mostra
  `successMessage` / `errorMessage` (15.1 segnalava che nessun template mostrava `errorMessage`).

#### 20.2 `matches/list.html` — fatto
- Model: `matches` (`List<Match>`), `teams`. Filtri `team1`, `team2`, `from`, `to`, `city` in GET, valori
  mantenuti dopo la ricerca. Pulsante *Nuova partita* solo `ADMIN`.
- Ogni partita è una riga cliccabile verso `/matches/{id}/details`: data, squadre, set vinti (o *VS* se non
  avviata), stato derivato come in 16.2 (`currentSet == null` → *Programmata*; altrimenti *Set n* in corso;
  `finished` → *Conclusa*, vincitore evidenziato), città.
- Usa solo nomi di squadre: nessun dato dell'arbitro raggiunge la pagina (rischio indiretto di 16.3).

#### 20.3 `matches/form.html` — fatto
- Model: `matchForm`, `formAction`, `teams`, `referee` (chiave ancora al singolare, 15.1). Un solo template per
  `/matches/create` e `/matches/{id}/recreate`: titolo, testo e pulsante cambiano se `formAction` contiene
  `recreate`, e in quel caso si spiega che la partita viene cancellata e ricreata (15.3).
- **Niente `th:field`:** nomi dei campi scritti a mano e valori letti con i metodi del record
  (`matchForm.teamHomeId()`), come in `teams/form.html` — resta il dubbio di 19.5 sulla lettura dei record da parte
  di `th:field`. Errori di campo e globali in un unico riquadro (`#fields.allErrors()`).
- `datetime-local` precompilato con i primi 16 caratteri di `LocalDateTime.toString()` (`yyyy-MM-ddTHH:mm`), il
  formato ISO che `@DateTimeFormat(iso = DATE_TIME)` accetta.
- Aiuto nel browser: la squadra scelta da una parte viene disabilitata dall'altra (la regola vera resta nel service).

#### 20.4 `DataSeeder` — **modifica al backend, da confermare col gruppo**
- **Arbitro demo in un blocco indipendente** (chiude il punto aperto di 15.8): prima era dentro "se il coach demo non
  esiste", quindi su un database già popolato `alsordi/test1234` non veniva mai creato e il login falliva.
- **Secondo coach demo con squadra** (`coach2/coach123`, *Polisportiva Remo Masi*, Rufina, 2 giocatori: `mgalli`,
  `afontana`), anch'esso in un blocco indipendente: servono due squadre per creare una partita e la pagina di
  registrazione coach non c'è ancora. Riprende il "secondo coach demo" citato in 4.

#### 20.5 Gestione arbitri (ADMIN) e conduzione partita (REFEREE) — fatto
- **`referees/list`** (`referees`; filtro per cognome; Dettagli/Modifica): mostra il flash **`tempPassword`** dopo la
  creazione, in un riquadro a parte con l'avviso che non sarà più visibile (16.5). **`referees/form`** (`refereeForm`,
  `formAction`; creazione se l'azione finisce con `/create`), **`referees/detail`** (`referee` = `RefereeDetailsDTO`).
- **`referee/matches`** (`matches` assegnate): stesse righe della lista partite, collegate a `/matches/{id}/play`,
  stato *Da avviare* / *Set n* / *Conclusa*.
- **`referee/play`** (`match`, `currentSet`, `scoreForm`): tabellone dei set vinti; tre stati — da avviare (POST
  `/matches/{id}/play`, con conferma), set in corso (POST `/matches/{id}/sets/{n}/close` con `teamHomePoints`,
  `teamGuestPoints`, pulsanti −/＋, regola 25/15 con 2 di scarto ricordata, conferma "definitivo" e pulsante
  disabilitato dopo l'invio contro il doppio invio), conclusa; tabella dei set.
- **Per provarla:** l'avvio è ammesso solo fra l'orario previsto e un'ora dopo (16.2) e la creazione vuole una data
  futura, quindi si crea una partita pochi minuti avanti e si attende l'orario.

#### 20.6 Prossime pagine (in ordine)
`matches/detail` → `scout/matchScouting` → `account/change_password` → `coaches/*` → rifacimento `teams/*`, `players/*`.

---

> **Metodo di lavoro concordato:** le modifiche al backend vengono **proposte e discusse** qui e poi
> **applicate dal gruppo** dopo verifica; questo registro tiene traccia di *deciso / applicato / da fare*.
