# CCloud+ API Reference

The app talks to one public catalogue API: a JSON/REST service that exposes movies,
series, seasons and episodes, plus the genre and country lists used by the filters.
Everything is read-only — the app keeps its own state (favourites, history, settings)
locally in `filesDir`.

- Source of truth for the URLs: [`core/config/ApiConfig.kt`](../app/src/main/java/com/farshidrezaei/ccloudplus/core/config/ApiConfig.kt)
- HTTP client: [`core/network/OkHttpClientProvider.kt`](../app/src/main/java/com/farshidrezaei/ccloudplus/core/network/OkHttpClientProvider.kt)
- Failover logic: [`data/repository/BaseRepository.kt`](../app/src/main/java/com/farshidrezaei/ccloudplus/data/repository/BaseRepository.kt)

---

## Hosts

| Role | Host | Notes |
|:---|:---|:---|
| Primary | `https://server-hi-speed-iran.info/api` | Every endpoint below is relative to this. |
| Helper 1 | `https://hostinnegar.com` | Mirror of the primary host. |
| Helper 2 | `https://windowsdiba.info` | Mirror of the primary host. |

The helper hosts are **path-compatible mirrors**: on failure the client replaces only the
scheme and host of the URL and keeps the same path, so a mirror must answer
`https://<helper>/api/...` exactly like the primary.

Requests are plain `GET` with an `OkHttpClient` tuned to:

- connect / read / write timeout: **30 s** each
- `retryOnConnectionFailure = true`
- optional DNS over HTTPS (`DnsOverHttps`) or custom DNS, selected by the user in Settings
  (`core/network/DnsBypass.kt`)

Failover order per call: **primary → helper 1 → helper 2**. The first 2xx body wins;
a non-2xx from the primary counts as a failure and moves to the next host.

---

## Authentication

There is no header, cookie or token. The API key is the **last path segment** of every
request, read from `ApiConfig.API_KEY`.

In this document and in every example the key is written as `<api_key>` — never copy a
real key into documentation, issues, logs or chat.

---

## Endpoint summary

| # | What | Method & path | Repository |
|:--|:---|:---|:---|
| 1 | Movies catalogue | `GET /api/movie/by/filtres/{genre_id}/{sort}/{page}/{api_key}` | `MovieRepository` |
| 2 | Series catalogue | `GET /api/serie/by/filtres/{genre_id}/{sort}/{page}/{api_key}` | `SeriesRepository` |
| 3 | Posters by country | `GET /api/poster/by/filtres/0/{country_id}/{sort}/{page}/{api_key}` | `CountryPostersRepository` |
| 4 | All genres | `GET /api/genre/all/{api_key}` | `GenreRepository` |
| 5 | All countries | `GET /api/country/all/{api_key}/` | `CountryRepository` |
| 6 | Search | `GET /api/search/{query}/{api_key}/` | `SearchRepository` |
| 7 | Seasons & episodes | `GET /api/season/by/serie/{series_id}/{api_key}/` | `SeasonsRepository` |

`{sort}` accepts exactly three values, mirrored by the client enum `FilterType`:

| `FilterType` | `{sort}` | Meaning |
|:---|:---|:---|
| `DEFAULT` | `created` | Newest additions first. |
| `BY_YEAR` | `year` | Ordered by release year. |
| `BY_IMDB` | `imdb` | Ordered by IMDb score. |

`{page}` is **0-based** (`0` is the first page). `{genre_id}` = `0` means "all genres".

---

## 1. Movies catalogue

```
GET /api/movie/by/filtres/{genre_id}/{sort}/{page}/{api_key}
```

```bash
curl "https://server-hi-speed-iran.info/api/movie/by/filtres/0/created/0/<api_key>"
```

Response: a JSON **array** of movie objects (`Movie`).

```json
[
  {
    "id": 15082,
    "type": "movie",
    "title": "نمونه عنوان",
    "description": "عنوان اصلی: ...\nامتیاز: ...\nکیفیت: 1080\n\nخلاصه داستان:\n...",
    "year": 2024,
    "imdb": 7.4,
    "rating": 8.0,
    "duration": "01:52:00",
    "image": "https://.../poster.jpg",
    "cover": "https://.../backdrop.jpg",
    "genres": [{ "id": 12, "title": "درام" }],
    "sources": [
      { "id": 91234, "quality": "1080p", "type": "dubbed", "url": "https://.../master.m3u8" }
    ],
    "country": [{ "id": 3, "title": "آمریکا", "image": "https://.../us.png" }]
  }
]
```

| Field | Type | Notes |
|:---|:---|:---|
| `id` | int | Title id. Used for detail routes, history and resume positions. |
| `type` | string | `movie` for this endpoint, `serie` for the series endpoint. |
| `title` | string | Persian title. |
| `description` | string | **Metadata sheet + synopsis.** See [The `description` field](#the-description-field). |
| `year` | int | Release year. |
| `imdb` | double | IMDb score. |
| `rating` | double | Site rating. |
| `duration` | string \| null | May be the literal `"null"` or `"N/A"`; the parser normalises both to `null`. |
| `image` | string | Portrait poster. |
| `cover` | string | Landscape backdrop. |
| `genres` | `Genre[]` | `{ id, title }`. |
| `sources` | `Source[]` | Playable streams, see below. |
| `country` | `Country[]` | `{ id, title, image }`. |

---

## 2. Series catalogue

```
GET /api/serie/by/filtres/{genre_id}/{sort}/{page}/{api_key}
```

Response: an array of series objects. The shape matches the movie object **minus `sources`** —
series streams live on their episodes (endpoint 7).

Client model: `Series` (`data/model/Series.kt`). `Series.toMovie()` adapts it to the shared UI
components with `sources = emptyList()`.

---

## 3. Posters filtered by country

```
GET /api/poster/by/filtres/0/{country_id}/{sort}/{page}/{api_key}
```

- The leading `0` is a fixed placeholder segment of the upstream route; the country selector is
  the second segment.
- Response: an array of **poster** objects — same fields as a movie object (`id`, `type`,
  `title`, `description`, `year`, `imdb`, `rating`, `duration`, `image`, `cover`, `genres`,
  `sources`, `country`).
- `Poster` is the generic "card" model: `Poster.toMovie()`, `Poster.toSeries()`,
  `Poster.isMovie()` and `Poster.isSeries()` (checks `type == "movie"` / `"serie"`) bridge it to
  the specialised screens.
- Used by the **Country** screen grid.

> This route is the only endpoint whose base URL is still written inside its repository
> (`CountryPostersRepository.BASE_URL`) rather than in `ApiConfig`.

---

## 4. Genres

```
GET /api/genre/all/{api_key}
```

```json
[{ "id": 1, "title": "اکشن" }, { "id": 2, "title": "کمدی" }]
```

Array of `Genre`. The client sorts the list by title before it reaches the filter rows.

---

## 5. Countries

```
GET /api/country/all/{api_key}/
```

```json
[{ "id": 3, "title": "آمریکا", "image": "https://.../us.png" }]
```

Array of `Country`. Note the **trailing slash** — the upstream route is served with it.

---

## 6. Search

```
GET /api/search/{query}/{api_key}/
```

- `{query}` is the search term, URL-encoded as UTF-8 with `%20` for spaces (the client
  re-encodes `+` to `%20`).
- Response is an **object**, not an array:

```json
{ "posters": [ { "id": 15082, "type": "movie", "title": "...", "...": "..." } ] }
```

Only the `posters` array is read. Each entry has the poster shape from endpoint 3, so a search
result can open either a movie or a series detail page.

```bash
curl "https://server-hi-speed-iran.info/api/search/%D8%AF%D8%B1%D8%A7%D9%85/<api_key>/"
```

Missing or empty `posters` is rendered as an empty result state, not an error.

---

## 7. Seasons and episodes

```
GET /api/season/by/serie/{series_id}/{api_key}/
```

```json
[
  {
    "id": 221,
    "title": "فصل 1",
    "episodes": [
      {
        "id": 9001,
        "title": "قسمت 1",
        "description": "...",
        "duration": "00:48:00",
        "image": "https://.../ep1.jpg",
        "sources": [
          { "id": 771, "quality": "720p", "type": "dubbed", "url": "https://.../ep1.m3u8" }
        ]
      }
    ]
  }
]
```

| Level | Fields |
|:---|:---|
| Season | `id`, `title`, `episodes[]` |
| Episode | `id`, `title`, `description`, `duration` (nullable), `image`, `sources[]` |

The order of the array is the season order and the order inside `episodes` is the playback
order — the player builds its previous/next episode playlist from exactly this response.
A missing `episodes` or `sources` array degrades to an empty list instead of failing.

---

## Shared objects

### `Source`

| Field | Type | Notes |
|:---|:---|:---|
| `id` | int | Stream id. |
| `quality` | string | e.g. `480p`, `720p`, `1080p`. |
| `type` | string | Audio/stream kind, e.g. dubbed or subtitled; shown as the quality label in the player. |
| `url` | string | Direct playable URL (HLS `.m3u8` in practice) handed to ExoPlayer. |

### `Genre` / `Country`

| Object | Fields |
|:---|:---|
| `Genre` | `id`, `title` |
| `Country` | `id`, `title`, `image` |

---

## The `description` field

`description` is **not** a plain synopsis: the upstream stores the whole information sheet in
it — original title, score, quality, size — and only at the end the story under its own
heading. `core/utils/DescriptionUtils.kt` extracts the useful parts:

- **Synopsis** — text after the first heading from `خلاصه داستان` / `خلاصه سریال` /
  `خلاصه فیلم` / `خلاصه انیمیشن` / `خلاصه:` / `Synopsis` / `Plot`, falling back to the first
  paragraph that is not a `label: value` metadata line.
- **Cast** — the value of a line starting with `کارگردان و بازیگران`, `بازیگران`, `ستارگان`,
  `ستارهها`, `Cast`, `Actors`, `Starring` or `Stars`, split on `,` / `،`.
- **Director** — the value of a line starting with `کارگردان` / `کارگردانان` / `Director`.
- Trailing promo blocks (`زیرنویس چسبیده`, `برچسبها`, `تگها`, …) are cut off, and payloads that
  only repeat quality/resolution labels are treated as "no synopsis".

Always run the raw value through these helpers rather than rendering `description` directly.

---

## Parsing and error handling

- Parsing is **lenient**: a single malformed item never fails the whole response. Items that
  throw while being parsed are skipped (`mapNotNullSafe` / `continue`), so one broken record
  hides itself instead of blanking a shelf.
- A body that is not the expected JSON array/object yields an **empty list**, which the UI
  renders as an empty state rather than an error.
- Missing strings get Persian fallbacks (`بدون عنوان`, `نامشخص`) and missing numbers default to
  `0` / `0.0`.
- HTTP failures surface as `AppError.Server(code)`; an empty body as `AppError.Parse()`; socket,
  TLS and timeout failures are translated by `ErrorHandler.parseException` into a clean
  `AppError` (with the Persian diagnostic copy used by `ErrorStateView` and its retry action).
- `SeasonsRepository`, `SearchRepository`, `GenreRepository`, `CountryRepository` and
  `CountryPostersRepository` wrap repository-level failures in `Exception("...: {message}")`;
  the two catalogue repositories rethrow `AppError` unchanged.

---

## Paging

All list endpoints are page-based and 0-indexed; the client asks for the next page when the grid
or shelf reaches its end and stops once a page comes back empty (there is no total-count field
in the responses). Home's ranked shelves additionally pre-fetch a few pages through
`ensurePages` so three rows can be filled without repeating posters.
