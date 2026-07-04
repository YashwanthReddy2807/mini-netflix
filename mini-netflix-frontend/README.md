# Mini Netflix — Frontend

A React (Vite) frontend for your mini-netflix microservices, with two sections:

1. **Stream** — search bar + genre filters + a grid of movies, click a ready title to play it (HLS via `hls.js`).
2. **Upload** — a login gate (credentials come from `.env`), then a form to register a movie and upload its video file with a progress bar.

## 1. Install

```bash
cd mini-netflix-frontend
npm install
```

## 2. Configure environment variables

Copy `.env.example` to `.env` and adjust if your services run on different hosts/ports:

```bash
cp .env.example .env
```

```
VITE_CONTENT_SERVICE_URL=http://localhost:8081
VITE_VIDEO_SERVICE_URL=http://localhost:8082
VITE_STREAMING_SERVICE_URL=http://localhost:8084

VITE_UPLOAD_USERNAME=admin
VITE_UPLOAD_PASSWORD=admin123
```

`VITE_UPLOAD_USERNAME` / `VITE_UPLOAD_PASSWORD` are the default credentials for the Upload tab.
This is a simple client-side gate suitable for a demo project — it is **not** real
authentication (there's no user/auth backend in your services), so don't rely on it to
protect anything sensitive. Change the values before sharing the app with anyone.

## 3. Run it

```bash
npm run dev
```

Opens at `http://localhost:5500` (dev server port is set in `vite.config.js`).

## 4. Backend requirements (important)

Your `content-service` and `video-service` controllers don't send CORS headers by
default, so the browser will block requests from `http://localhost:5500`.
`streaming-service` already has `@CrossOrigin(origins = "*")`, so that one works as-is.

Updated controllers are included in `patches/`:

- **`ContentController.java`** — adds `@CrossOrigin(origins = "*")`.
- **`VideoController.java`** — adds `@CrossOrigin(origins = "*")`.
- **`StreamingController.java`** — unchanged, included for reference only.

To apply: replace the corresponding files in your backend project with the ones in
`patches/`, then **rebuild and fully restart** `content-service` and `video-service`
(a hot-reload sometimes won't pick up a new class-level annotation — stop the process
and re-run it). If you still see a CORS error after that, double-check the service is
actually running the updated jar/class, not a cached build.

For production you'd want to restrict `@CrossOrigin` to your actual frontend origin
instead of `*`.

## How the two sections map to your services

| Feature | Method & Endpoint | Service | Port |
|---|---|---|---|
| Search by title | `GET /api/v1/movies/search?title=` | content-service | 8081 |
| Browse by genre | `GET /api/v1/movies/genre/{genre}` | content-service | 8081 |
| Add movie metadata | `POST /api/v1/movies` | content-service | 8081 |
| Upload video file | `POST /api/v1/videos/upload/{movieId}` | video-service | 8082 |
| Get playable stream | `GET /api/v1/stream/{movieId}` | streaming-service | 8084 |

The "catalog" view on the Stream tab loads by calling search with an empty title, which
relies on your search query matching everything when given a blank string. If your
`searchMovies` repository query doesn't behave that way, use the genre chips to browse
instead, or wire up `GET /api/v1/movies` (now that it's fixed) as a proper "list all"
call in `src/api.js`.

A newly uploaded video won't be playable immediately — it goes `PENDING → UPLOADED →
ENCODING → ENCODED → READY` as Kafka/FFmpeg process it in the background. The card shows
its live status and only becomes playable once it reaches `READY`.

### How playback signing works

`GET /api/v1/stream/{movieId}` returns a presigned URL for the **master** HLS playlist
only. The quality-level playlists it references inside are relative S3 paths that are
**not** presigned. `VideoPlayerModal.jsx` uses hls.js's `xhrSetup` hook to detect any
`.m3u8` request that isn't already signed (no `X-Amz` query params) and reroutes it
through `GET /api/v1/stream/{movieId}/playlist?path=...`, which signs it on the fly —
mirroring the logic in your original `netflix-player.html` reference demo. Safari's
native HLS playback can't use this hook, so native playback there only works if your
playlists are already fully self-signed.

## Project structure

```
mini-netflix-frontend/
  .env.example
  src/
    api.js              # fetch calls to the three backend services
    auth.js             # env-backed login gate for the Upload tab
    index.css           # design system
    App.jsx             # tab switcher (Stream / Upload)
    components/
      StreamingSection.jsx
      MovieCard.jsx
      VideoPlayerModal.jsx
      UploadLogin.jsx
      UploadSection.jsx
  patches/              # optional backend CORS/mapping fixes, see above
```
