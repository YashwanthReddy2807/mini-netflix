import { useState } from 'react'
import { attemptLogin } from '../auth'

export default function UploadLogin({ onSuccess }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')

  function handleSubmit(e) {
    e.preventDefault()
    if (attemptLogin(username, password)) {
      setError('')
      onSuccess()
    } else {
      setError('Incorrect username or password.')
    }
  }

  return (
    <section>
      <div className="section-head">
        <div>
          <p className="section-eyebrow">Restricted Area</p>
          <h2 className="section-title">Uploader sign-in</h2>
        </div>
      </div>

      <form className="panel" onSubmit={handleSubmit}>
        {error && <div className="form-msg error">{error}</div>}

        <div className="field">
          <label>Username</label>
          <input
            type="text"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoFocus
          />
        </div>

        <div className="field">
          <label>Password</label>
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </div>

        <button type="submit" className="btn btn-signal" style={{ width: '100%' }}>
          Sign In
        </button>

        <p className="form-msg info" style={{ marginTop: '16px', marginBottom: 0 }}>
          Default credentials are read from VITE_UPLOAD_USERNAME / VITE_UPLOAD_PASSWORD
          in your .env file.
        </p>
      </form>
    </section>
  )
}
