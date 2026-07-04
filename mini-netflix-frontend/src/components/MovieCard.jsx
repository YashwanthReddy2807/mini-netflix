function formatStatus(status) {
  return (status || "PENDING").toLowerCase();
}

export default function MovieCard({ movie, onPlay }) {
  console.log("Rendering Movie:", movie);

  const canPlay = movie?.videoStatus === "READY";

  return (
    <div className="movie-card">
      <div
        className="movie-thumb"
        style={
          movie?.thumbnailUrl
            ? {
                backgroundImage: `url(${movie.thumbnailUrl})`,
                backgroundSize: "cover",
                backgroundPosition: "center",
              }
            : undefined
        }
        onClick={() => {
          if (canPlay) {
            onPlay(movie);
          }
        }}
      >
        {!movie?.thumbnailUrl && (
          <span style={{ color: "#888" }}>
            NO THUMBNAIL
          </span>
        )}

        <span className={`movie-status ${formatStatus(movie?.videoStatus)}`}>
          {movie?.videoStatus || "PENDING"}
        </span>

        {canPlay && (
          <div className="play-overlay">
            <div className="play-icon">▶</div>
          </div>
        )}
      </div>

      <div className="movie-body">
        <p className="movie-title">
          {movie?.title || "Untitled Movie"}
        </p>

        <div className="movie-meta">
          <span>{movie?.genre || "Unknown Genre"}</span>

          {movie?.releaseYear && (
            <span>{movie.releaseYear}</span>
          )}

          {movie?.durationMinutes && (
            <span>{movie.durationMinutes} min</span>
          )}

          {movie?.rating && (
            <span>★ {movie.rating}</span>
          )}
        </div>

        <p className="movie-desc">
          {movie?.description || "No description available."}
        </p>

        {canPlay ? (
          <button
            className="btn btn-signal"
            onClick={() => onPlay(movie)}
          >
            ▶ Play
          </button>
        ) : (
          <button className="btn" disabled>
            Not Ready Yet
          </button>
        )}
      </div>
    </div>
  );
}