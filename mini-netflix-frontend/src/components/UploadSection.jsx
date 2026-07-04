import { useState } from 'react'
import { GENRES, addMovie, uploadVideoFile } from '../api'
import { currentUploader, logout } from '../auth'

const EMPTY_FORM = {
  title: '',
  description: '',
  genre: GENRES[0],
  director: '',
  releaseYear: new Date().getFullYear(),
  rating: '',
  thumbnailUrl: '',
  durationMinutes: '',
  cast: '',
}

export default function UploadSection({ onLogout }) {
  const [form, setForm] = useState(EMPTY_FORM)
  const [file, setFile] = useState(null)
  const [movie, setMovie] = useState(null)
  const [progress, setProgress] = useState(0)
  const [stage, setStage] = useState('idle') // idle | saving | uploading | done
  const [message, setMessage] = useState(null) // { type: 'ok' | 'error' | 'info', text }

  function updateField(key, value) {
    setForm((prev) => ({ ...prev, [key]: value }))
  }

  async function handleCreateMovie(e) {
    e.preventDefault()
    setMessage(null)
    setStage('saving')
    try {
      const payload = {
        ...form,
        releaseYear: Number(form.releaseYear) || 0,
        rating: Number(form.rating) || 0,
        durationMinutes: Number(form.durationMinutes) || 0,
      }
      const created = await addMovie(payload)
      setMovie(created)
      setMessage({ type: 'ok', text: `Movie catalog entry created (id: ${created.id}). Now attach the video file.` })
      setStage('idle')
    } catch (err) {
      setMessage({ type: 'error', text: err.message || 'Failed to create movie entry.' })
      setStage('idle')
    }
  }

  async function handleUpload(e) {
    e.preventDefault()
    if (!movie || !file) return
    setMessage(null)
    setStage('uploading')
    setProgress(0)
    try {
      const result = await uploadVideoFile(movie.id, file, setProgress)
      setMessage({ type: 'ok', text: result || 'Upload complete. Encoding has started automatically.' })
      setStage('done')
    } catch (err) {
      setMessage({ type: 'error', text: err.message || 'Video upload failed.' })
      setStage('idle')
    }
  }

  function resetAll() {
    setForm(EMPTY_FORM)
    setFile(null)
    setMovie(null)
    setProgress(0)
    setStage('idle')
    setMessage(null)
  }

  return (
    <section>
      <div className="section-head">
        <div>
          <p className="section-eyebrow">Video Service · Content Service</p>
          <h2 className="section-title">Upload a title</h2>
        </div>
      </div>

      <div className="uploader-badge">
        <span>Signed in as <b>{currentUploader()}</b></span>
        <button className="link-btn" onClick={() => { logout(); onLogout(); }}>Sign out</button>
      </div>

      {message && <div className={`form-msg ${message.type}`}>{message.text}</div>}

      {!movie && (
        <form className="panel-wide" onSubmit={handleCreateMovie}>
          <div className="field">
            <label>Title *</label>
            <input required value={form.title} onChange={(e) => updateField('title', e.target.value)} />
          </div>

          <div className="field">
            <label>Description</label>
            <textarea rows={3} value={form.description} onChange={(e) => updateField('description', e.target.value)} />
          </div>

          <div className="field-row">
            <div className="field">
              <label>Genre *</label>
              <select value={form.genre} onChange={(e) => updateField('genre', e.target.value)}>
                {GENRES.map((g) => (
                  <option key={g} value={g}>{g.replace('_', ' ')}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Director</label>
              <input value={form.director} onChange={(e) => updateField('director', e.target.value)} />
            </div>
          </div>

          <div className="field-row">
            <div className="field">
              <label>Release Year</label>
              <input type="number" value={form.releaseYear} onChange={(e) => updateField('releaseYear', e.target.value)} />
            </div>
            <div className="field">
              <label>Rating (0-10)</label>
              <input type="number" step="0.1" value={form.rating} onChange={(e) => updateField('rating', e.target.value)} />
            </div>
          </div>

          <div className="field-row">
            <div className="field">
              <label>Duration (minutes)</label>
              <input type="number" value={form.durationMinutes} onChange={(e) => updateField('durationMinutes', e.target.value)} />
            </div>
            <div className="field">
              <label>Thumbnail URL</label>
              <input value={form.thumbnailUrl} onChange={(e) => updateField('thumbnailUrl', e.target.value)} />
            </div>
          </div>

          <div className="field">
            <label>Cast</label>
            <input value={form.cast} onChange={(e) => updateField('cast', e.target.value)} placeholder="Comma-separated names" />
          </div>

          <button type="submit" className="btn btn-signal" disabled={stage === 'saving'}>
            {stage === 'saving' ? 'Saving…' : 'Save catalog entry'}
          </button>
        </form>
      )}

      {movie && stage !== 'done' && (
        <form className="panel-wide" onSubmit={handleUpload}>
          <div className="field">
            <label>Video file for "{movie.title}"</label>
            <input
              type="file"
              accept="video/*"
              onChange={(e) => setFile(e.target.files?.[0] ?? null)}
            />
          </div>

          {stage === 'uploading' && (
            <div className="progress-track">
              <div className="progress-fill" style={{ width: `${progress}%` }} />
            </div>
          )}

          <div style={{ display: 'flex', gap: '10px', marginTop: '16px' }}>
            <button type="submit" className="btn btn-signal" disabled={!file || stage === 'uploading'}>
              {stage === 'uploading' ? `Uploading… ${progress}%` : 'Upload video'}
            </button>
            <button type="button" className="btn" onClick={resetAll}>
              Start a new title instead
            </button>
          </div>
        </form>
      )}

      {stage === 'done' && (
        <div className="panel-wide">
          <p className="movie-desc" style={{ marginBottom: '16px' }}>
            "{movie.title}" was uploaded and queued for encoding. It will appear on the
            streaming side once processing reaches READY status.
          </p>
          <button className="btn btn-signal" onClick={resetAll}>Upload another title</button>
        </div>
      )}
    </section>
  )
}
