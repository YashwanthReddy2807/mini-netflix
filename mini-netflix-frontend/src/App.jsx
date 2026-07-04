import { useState } from 'react'
import StreamingSection from './components/StreamingSection'
import UploadSection from './components/UploadSection'
import UploadLogin from './components/UploadLogin'
import { currentUploader } from './auth'

export default function App() {
  const [tab, setTab] = useState('stream') // 'stream' | 'upload'
  const [authed, setAuthed] = useState(Boolean(currentUploader()))

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-mark"><span>M</span></div>
          <div>
            <div className="brand-text">MINI // NETFLIX</div>
            <div className="brand-sub">Microservice Streaming Rig</div>
          </div>
        </div>

        <nav className="tab-switch">
          <button
            className={tab === 'stream' ? 'active' : ''}
            onClick={() => setTab('stream')}
          >
            Stream
          </button>
          <button
            className={tab === 'upload' ? 'active' : ''}
            onClick={() => setTab('upload')}
          >
            Upload
          </button>
        </nav>
      </header>

      <main className="main-area">
        {tab === 'stream' && <StreamingSection />}
        {tab === 'upload' && (
          authed
            ? <UploadSection onLogout={() => setAuthed(false)} />
            : <UploadLogin onSuccess={() => setAuthed(true)} />
        )}
      </main>

      <footer className="footer-note">
        content-service :8081 · video-service :8082 · streaming-service :8084
      </footer>
    </div>
  )
}
