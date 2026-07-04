import { useEffect, useState } from 'react'
import {
  GENRES,
  getAllMovies,
  getMoviesByGenre,
  searchMovies,
} from '../api'
import MovieCard from './MovieCard'
import VideoPlayerModal from './VideoPlayerModal'

export default function StreamingSection() {
  const [query, setQuery] = useState('')
  const [activeGenre, setActiveGenre] = useState(null)
  const [movies, setMovies] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [playingMovie, setPlayingMovie] = useState(null)

  // ---------------- Load All Movies ----------------

  async function loadMovies() {
    setLoading(true)
    setError('')
    setActiveGenre(null)
    setQuery('')

    try {
      const results = await getAllMovies()

      console.log('Movies received:', results)
      console.log('Is Array:', Array.isArray(results))

      if (Array.isArray(results)) {
        setMovies(results)
      } else {
        console.error('Expected array but got:', results)
        setMovies([])
      }
    } catch (err) {
      console.error('Load Movies Error:', err)
      setError(err.message || 'Could not load movies.')
      setMovies([])
    } finally {
      setLoading(false)
    }
  }

  // ---------------- Search ----------------

  async function runSearch(title) {
    if (!title.trim()) {
      return loadMovies()
    }

    setLoading(true)
    setError('')
    setActiveGenre(null)

    try {
      const results = await searchMovies(title)

      console.log('Search Results:', results)

      setMovies(Array.isArray(results) ? results : [])
    } catch (err) {
      console.error('Search Error:', err)
      setError(err.message || 'Search failed.')
      setMovies([])
    } finally {
      setLoading(false)
    }
  }

  // ---------------- Genre ----------------

  async function runGenreFilter(genre) {
    setLoading(true)
    setError('')
    setActiveGenre(genre)
    setQuery('')

    try {
      const results = await getMoviesByGenre(genre)

      console.log('Genre Results:', results)

      setMovies(Array.isArray(results) ? results : [])
    } catch (err) {
      console.error('Genre Error:', err)
      setError(err.message || 'Genre filter failed.')
      setMovies([])
    } finally {
      setLoading(false)
    }
  }

  // ---------------- Initial Load ----------------

  useEffect(() => {
    loadMovies()
  }, [])

  console.log('Rendering Movies:', movies)

  return (
    <section>
      <div className="section-head">
        <div>
          <p className="section-eyebrow">
            Content Service · Streaming Service
          </p>

          <h2 className="section-title">
            Browse the catalog
          </h2>
        </div>
      </div>

      {/* Search */}

      <div className="search-row">
        <input
          className="search-input"
          placeholder="Search by title..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              runSearch(query)
            }
          }}
        />

        <button
          className="btn btn-signal"
          onClick={() => runSearch(query)}
        >
          Search
        </button>

        <button
          className="btn"
          onClick={loadMovies}
        >
          Browse All
        </button>
      </div>

      {/* Genres */}

      <div className="genre-strip">
        {GENRES.map((genre) => (
          <button
            key={genre}
            className={`genre-chip ${
              activeGenre === genre ? 'active' : ''
            }`}
            onClick={() => runGenreFilter(genre)}
          >
            {genre.replace('_', ' ')}
          </button>
        ))}
      </div>

      {/* Loading */}

      {loading && (
        <div className="state-block">
          Loading movies...
        </div>
      )}

      {/* Error */}

      {!loading && error && (
        <div className="state-block error">
          <div>{error}</div>

          <br />

          Make sure:

          <br />

          ✔ Content Service is running

          <br />

          ✔ CORS is enabled

          <br />

          ✔ Endpoint returns JSON
        </div>
      )}

      {/* Empty */}

      {!loading && !error && movies.length === 0 && (
        <div className="state-block">
          No movies found.
        </div>
      )}

      {/* Movies */}

      {!loading && !error && movies.length > 0 && (
        <div className="movie-grid">
          {movies.map((movie) => (
            <MovieCard
              key={movie.id}
              movie={movie}
              onPlay={setPlayingMovie}
            />
          ))}
        </div>
      )}

      {/* Player */}

      {playingMovie && (
        <VideoPlayerModal
          movie={playingMovie}
          onClose={() => setPlayingMovie(null)}
        />
      )}
    </section>
  )
}