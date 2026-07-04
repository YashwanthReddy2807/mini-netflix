const CONTENT_URL =
  import.meta.env.VITE_CONTENT_SERVICE_URL || "http://localhost:8081";

const VIDEO_URL =
  import.meta.env.VITE_VIDEO_SERVICE_URL || "http://localhost:8082";

export const STREAMING_URL =
  import.meta.env.VITE_STREAMING_SERVICE_URL || "http://localhost:8084";

export const GENRES = [
  "ACTION",
  "COMEDY",
  "DRAMA",
  "HORROR",
  "THRILLER",
  "ROMANCE",
  "DOCUMENTARY",
  "ANIMATION",
  "SCI_FIC",
];

async function handle(responsePromise) {
  const response = await responsePromise;

  if (!response.ok) {
    let detail = "";

    try {
      detail = await response.text();
    } catch {}

    throw new Error(detail || `Request failed with status ${response.status}`);
  }

  const contentType = response.headers.get("content-type") || "";

  if (contentType.includes("application/json")) {
    return await response.json();
  }

  return await response.text();
}

// ---------------- Content Service ----------------

export async function getAllMovies() {
  return handle(fetch(`${CONTENT_URL}/api/v1/movies`));
}

export async function searchMovies(title) {
  const q = encodeURIComponent(title || "");
  return handle(fetch(`${CONTENT_URL}/api/v1/movies/search?title=${q}`));
}

export async function getMoviesByGenre(genre) {
  return handle(fetch(`${CONTENT_URL}/api/v1/movies/genre/${genre}`));
}

export async function getMovieById(movieId) {
  return handle(fetch(`${CONTENT_URL}/api/v1/movies/${movieId}`));
}

export async function addMovie(movieRequest) {
  return handle(
    fetch(`${CONTENT_URL}/api/v1/movies`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(movieRequest),
    })
  );
}

// ---------------- Video Service ----------------

export function uploadVideoFile(movieId, file, onProgress) {
  const formData = new FormData();
  formData.append("file", file);

  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();

    xhr.open("POST", `${VIDEO_URL}/api/v1/videos/upload/${movieId}`);

    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100));
      }
    };

    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(xhr.responseText);
      } else {
        reject(
          new Error(xhr.responseText || `Upload failed (${xhr.status})`)
        );
      }
    };

    xhr.onerror = () => reject(new Error("Network Error"));

    xhr.send(formData);
  });
}

// ---------------- Streaming Service ----------------

export async function getStreamingUrl(movieId) {
  return handle(fetch(`${STREAMING_URL}/api/v1/stream/${movieId}`));
}