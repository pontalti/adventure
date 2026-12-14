# Adventure Book: backend

Spring Boot backend of the **Adventure Book** application: it reads the adventure books,
validates them, and runs the games (sections, choices, consequences, health), with saved
progress and book uploads.

The Angular frontend lives in a separate project, [`adventureWeb`](../adventureWeb). It also
holds the `docker-compose.yml` that runs both.

| Objective | Status |
| --- | --- |
| 1. Library: list, search and filter the books | done |
| 2. Play a book without consequences | done |
| 3. Play with consequences and health | done |
| 4. (extra) Save the progression | done |
| 5. (extra) Add new books | done |

---

## Quick start

**Requirements:** Java 25. Maven is not needed: the wrapper downloads it (3.10.2).

```bash
# Run the API on http://localhost:8080
sh mvnw spring-boot:run -pl adventure-bootstrap        # Linux / macOS / Git Bash
mvnw.cmd spring-boot:run -pl adventure-bootstrap       # Windows

# Build and run every test (unit, slice, end-to-end, architecture)
sh mvnw clean verify
```

`sh mvnw` works even when the file lost its execute permission (for example after
unzipping on Linux or macOS).

Once the API is running:

- API documentation: <http://localhost:8080/swagger-ui.html>
- Health check: <http://localhost:8080/actuator/health>

## Docker

The backend has its own `Dockerfile` and `docker-compose.yml`, which run the API with its
book storage (RustFS), without the frontend:

```bash
docker compose up -d --build
```

| Service | URL | Notes |
| --- | --- | --- |
| api | http://localhost:8080 | Builds the image with Maven (all tests run during the build) |
| rustfs | http://localhost:9001/rustfs/console/ | Web console of the book storage (S3 API on port 9000); user rustfsadmin, password rustfsadmin |

- **Books:** in Docker the API uses the s3 storage: on the first start it copies the provided
  books into the bucket `adventure-books` (folder `books/`), and uploads go there too. See
  "Book storage" below.
- **Credentials:** rustfsadmin by default; set `RUSTFS_ACCESS_KEY` and `RUSTFS_SECRET_KEY` (in
  the shell or in a `.env` file next to `docker-compose.yml`) to change them for both services.
- **Data:** books in the `rustfs-data` volume, saved games in the `adventure-games` volume.
  `docker compose down -v` removes both and starts over with the provided books only.
- **Debugging:** port 8000 is open for a Java remote debugger.

To run the whole application (backend, RustFS and the Angular frontend), use the
`docker-compose.yml` of the frontend instead, see the
[frontend README](../adventureWeb/README.md#docker). Both files use the same container names
and ports, so stop one (`docker compose down`) before starting the other.

---

## Architecture

The project is a **hexagonal (ports and adapters)** Maven multi-module build. Each layer is a
module, so the dependency rules are enforced by the compiler, and checked once more by ArchUnit.

| Module | Responsibility | Depends on |
| --- | --- | --- |
| adventure-domain | Books, sections, options, consequences, validation rules, reading time, game session, health. Plain Java, no framework. | nothing |
| adventure-application | Use cases (ports in), ports out (BookRepository, GameRepository, BookParser) and the services implementing the use cases. No framework. | domain |
| adventure-adapter-in-rest | REST controllers, request/response DTOs, RFC 9457 error handling, CORS | application |
| adventure-adapter-out-persistence | JSON book format, book repositories (files or S3) and game repositories (files) | application |
| adventure-bootstrap | Spring Boot main class, wiring of the use cases as beans, configuration | all |
| adventure-architecture-tests | ArchUnit rules: domain and application are framework-free, adapters don't know each other, REST only uses ports in | all (test scope) |

Notable choices:

- **The application services have no Spring annotation.** They are created with `@Bean` in
  `UseCaseConfiguration`, and controllers depend on the use case interfaces only.
- **Adapters can be swapped by configuration.** Games are stored in files
  (`FileGameRepository`) or in memory (`InMemoryGameRepository`) depending on
  `adventure.games.storage`; nothing else changes.
- **The application never sees JSON.** Reading the book format is a driven port
  (`BookParser`) implemented by the persistence adapter, so the same parsing rules apply to
  the provided books and to uploaded ones.

---

## The provided books

Several books contain deliberate traps; the organizers confirmed that they are part of the
exercise. Each one is handled as follows:

| Book | Trap | How it is handled |
| --- | --- | --- |
| dragon-quest.json | Empty file (0 bytes) | Logged and skipped at startup; the application starts normally |
| the-prisoner.json | Section ids as numbers (20) and as strings ("500") | Both read as the same integer id |
| the-prisoner.json | Section 666 has no options and is not an ending (unreachable) | Listed as invalid: the rule does not exempt unreachable sections |
| crystal-caverns.json | Section 666 has no options and is reachable from section 900 | Listed as invalid |
| pirates-jade-sea.json | The beginning points to a missing section (999); section 666 has no options; an unknown "type" field at book level | Listed as invalid; unknown fields are ignored |
| all | Consequence values as strings ("6") | Read as integers |

**Invalid books are listed, not hidden.** The library shows each one with the reasons it
cannot be played, and starting it is refused with `422`. A file that is not a book at all
(empty, malformed) is skipped instead.

Since none of the provided books is valid, the project adds its own valid book,
**`demo-lost-temple.json` ("The Lost Temple")**, so the game can actually be played. It
covers damage, healing, death and two different endings. The provided files are left
untouched.

### Validation rules

A book is invalid when it has no beginning or more than one, no ending, an option pointing
to a missing section, or a non-ending section without options. Duplicate section ids are
also reported, since they make navigation ambiguous. **All** violations are collected, so
every problem is reported at once.

---

## Game rules and design decisions

The organizers left these points to the game design:

- **The player starts with 10 health points, with no upper limit.** `GAIN_HEALTH` can take
  the player above 10, and the health bar in the UI stretches to the new maximum.
- **The consequence of a choice is applied before moving.** When health reaches 0, the
  player dies **on the current section**, without moving to the next one.
- **The game ends** when an ending section is reached (`COMPLETED`) or health reaches 0
  (`DEAD`). No more choices are accepted after that (`409`).
- **Consequences stay hidden until chosen:** options only expose their index and text.

### Book metadata

The design shows a description, category, tags, duration and number of chapters for each
book, but the JSON files only contain a title, author and difficulty. The organizers asked
to add this metadata. To keep the provided files exactly as received (testers can upload
them as they are):

- **Description, category and tags** come from `book-metadata.json`, a separate file mapping
  book ids to their metadata. Book files may also carry these fields themselves; they are
  optional, and the separate file takes precedence.
- **Chapters** are the number of sections.
- **Duration** is computed by the domain (`ReadingTime`): every word of the sections and
  choices at 200 words per minute, plus 15 seconds per decision. It is the time to read the
  whole book, an upper bound for one playthrough, and it works for uploaded books too.

---

## Saved progress (objective 4)

- **Every game is stored after each choice**, as one JSON file per game in `data/games/`.
  Writes go to a temporary file first and are then moved into place, so a crash never leaves
  a half-written game behind. Games survive a restart.
- There are no user accounts, so the frontend remembers **which** games belong to the player
  (in the browser), and offers "Continue" in the library. The server only guarantees that the
  game exists.

## Adding books (objective 5)

`POST /api/books` (multipart) takes a book file **in the same format as the provided ones**,
with an optional description, category and tags.

- The book id comes from the file name (`My Quest (v2).json` becomes `my-quest-v2`), reduced
  to letters, digits and dashes so it is always a safe file name.
- **A book breaking the rules is added**, and reported as not playable, like the provided ones.
- **A file that is not a book** (empty, malformed JSON, missing title or difficulty) is
  refused with `400` and the reason.
- **An existing id** (for example, uploading `crystal-caverns.json` again) is refused with `409`.
- Files are limited to 1 MB (`413` beyond that).
- Uploaded books are kept by the book storage (below) and loaded again at startup. They can
  never replace a provided book.

## Book storage: files or RustFS (S3)

The `BookRepository` port has two adapters, chosen with `adventure.books.storage`:

| Storage | When | Provided books | Uploaded books |
| --- | --- | --- | --- |
| file (default) | Running locally (IDE, mvnw spring-boot:run) | Read from the classpath (src/main/resources/books) | Files in data/books/ |
| s3 | Running with Docker (set by docker-compose.yml) | Copied into the bucket on the first start | Objects in the bucket |

With `s3`, the books live in the bucket `adventure-books` of a RustFS container
(S3-compatible), under the prefix `books/`. At startup the application:

1. waits until RustFS answers (up to `adventure.books.s3.startup-timeout`, 60 s), since the
   containers start together;
2. creates the bucket if it does not exist;
3. **if the bucket holds no book yet**, copies the provided book files into it byte for byte,
   the empty `dragon-quest.json` and the invalid ones included, so the library looks the same
   as when running locally;
4. loads every book of the bucket, with the same reader and the same metadata file as the
   file storage.

From then on the bucket is the source of truth: an upload is written to it, and a later
start never seeds again, so uploads are never overwritten. To start over, remove the RustFS
volume (`docker compose down -v`).

The metadata file (`book-metadata.json`) stays in the application in both modes. Saved games
stay in files in both modes too: sharing them would need user accounts.

To check the files, open the RustFS console at http://localhost:9001/rustfs/console/ and sign
in with user `rustfsadmin` and password `rustfsadmin` (or the values of `RUSTFS_ACCESS_KEY` and
`RUSTFS_SECRET_KEY`). The books are in the bucket `adventure-books`, folder `books/`.

---

## REST API

| Method and path | Purpose | Errors |
| --- | --- | --- |
| GET /api/books?search=&difficulty=&category= | List books sorted by title, each with whether it is playable and why not. The search matches title, author, category and tags. | 400 unknown difficulty |
| GET /api/books/{bookId} | One book | 404 |
| POST /api/books (multipart: file, description, category, tags) | Add a book | 400, 409, 413 |
| POST /api/games {"bookId"} | Start a game at the beginning (201 + Location) | 404, 422 with violations, 400 |
| GET /api/games/{gameId} | Current state of a game (to resume it) | 404, 400 malformed id |
| POST /api/games/{gameId}/choices {"optionIndex"} | Choose an option (zero-based index) | 422 unknown option, 409 game over, 400 |

Every error is an RFC 9457 `ProblemDetail` with a readable `title` and `detail`.

## Configuration

| Property | Default | Meaning |
| --- | --- | --- |
| adventure.books.storage | file | "file" (local files) or "s3" (RustFS bucket) |
| adventure.books.location | the .json files in classpath:books/ | Provided books (seed of the bucket with s3) |
| adventure.books.metadata | classpath:book-metadata.json | Description, category and tags of the books |
| adventure.books.upload-directory | data/books | Uploaded books (file storage) |
| adventure.books.s3.endpoint | http://localhost:9000 | S3 API of RustFS (s3 storage) |
| adventure.books.s3.access-key, secret-key | rustfsadmin | Credentials of RustFS |
| adventure.books.s3.bucket | adventure-books | Bucket of the books, created when missing |
| adventure.books.s3.prefix | books/ | Key prefix of the book files |
| adventure.books.s3.seed | true | Copy the provided books into an empty bucket |
| adventure.books.s3.startup-timeout | 60s | How long to wait for RustFS at startup |
| adventure.games.storage | file | "file" (survives restarts) or "memory" |
| adventure.games.directory | data/games | Saved games |
| adventure.cors.allowed-origins | http://localhost:4200 | Origins allowed to call the API directly |

Any property can be set through an environment variable, for example
`ADVENTURE_GAMES_DIRECTORY=/app/data/games` or `ADVENTURE_BOOKS_STORAGE=s3`.

To try the s3 storage without the whole Docker setup, start only RustFS
(`docker compose up -d rustfs`, in this folder) and run the API with `ADVENTURE_BOOKS_STORAGE=s3`.

---

## Tests

`sh mvnw clean verify` runs every test of every layer:

- **Domain:** validation rules, game rules (damage, healing, death, endings), reading time,
  book id derivation.
- **Application:** use cases with in-memory fakes instead of mocks.
- **Persistence:** the real provided files (mixed ids, empty file, unknown fields), metadata,
  saved games across a simulated restart, uploaded books. The S3 storage is tested over an
  in-memory S3 (seeding, no reseeding, uploads, restart, waiting for the store) and against a
  real RustFS with Testcontainers; that last test is skipped when Docker is not running (for
  example inside the Docker image build).
- **REST:** `@WebMvcTest` slices with the real services over in-memory repositories.
- **End to end:** `@SpringBootTest` with the real files. It plays the demo book to the
  treasure and to death, and uploads the provided files.
- **Architecture:** ArchUnit rules on the module boundaries.

Spring tests write their saved games and uploaded books under `target/`, never in `data/`.

## Possible improvements

- **Storage:** a database for games and book metadata, a new adapter behind the existing ports.
- **Players:** user accounts, so saved games follow the player instead of the browser.
- **Playthrough duration:** estimate it from the paths between the beginning and the
  endings, instead of the whole book.
