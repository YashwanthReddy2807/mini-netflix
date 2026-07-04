import { useEffect, useRef, useState } from 'react'
import Hls from 'hls.js'
import { getStreamingUrl, STREAMING_URL } from '../api'

export default function VideoPlayerModal({ movie, onClose }) {
  const videoRef = useRef(null)
  const hlsRef = useRef(null)
  const [status, setStatus] = useState('Requesting signed stream...')
  const [streamInfo, setStreamInfo] = useState(null)
  const [errored, setErrored] = useState(false)

  useEffect(() => {
    let cancelled = false

    async function load() {
      try {
        const data = await getStreamingUrl(movie.id)
        if (cancelled) return
        setStreamInfo(data)
        setStatus('')
        playHls(data.streamingUrl)
      } catch (err) {
        if (!cancelled) {
          setErrored(true)
          setStatus(err.message || 'This title is not ready to stream yet.')
        }
      }
    }

    function playHls(masterUrl) {
      const video = videoRef.current
      if (!video) return

      if (Hls.isSupported()) {
        const hls = new Hls({
          // The master playlist is presigned, but the quality-level playlists
          // it references are relative S3 paths that are NOT signed. Those
          // requests need to be rerouted through streaming-service's
          // /{movieId}/playlist?path=... endpoint, which signs them on the fly.
          xhrSetup: (xhr, url) => {
            if (url.includes('.m3u8') && !url.includes('X-Amz')) {
              const relativePath = url.includes('.amazonaws.com/')
                ? url.split('.amazonaws.com/')[1]
                : url

              const signedRequestUrl =
                `${STREAMING_URL}/api/v1/stream/${movie.id}/playlist` +
                `?path=${encodeURIComponent(relativePath)}`

              xhr.open('GET', signedRequestUrl, true)
              return
            }
            xhr.open('GET', url, true)
          },
        })

        hlsRef.current = hls
        hls.loadSource(masterUrl)
        hls.attachMedia(video)

        hls.on(Hls.Events.MANIFEST_PARSED, () => {
          video.play().catch(() => {
            // Autoplay can be blocked by the browser; the visible controls let
            // the person press play manually, so this is safe to ignore.
          })
        })

        hls.on(Hls.Events.ERROR, (_event, data) => {
          if (data.fatal) {
            setErrored(true)
            setStatus('Playback error: ' + data.details)
          }
        })
      } else if (video.canPlayType('application/vnd.apple.mpegurl')) {
        // Safari has native HLS support, but can't apply the xhrSetup signing
        // trick above, so this path only works if your playlists are fully
        // self-signed already.
        video.src = masterUrl
      } else {
        setErrored(true)
        setStatus('HLS playback is not supported in this browser.')
      }
    }

    load()

    return () => {
      cancelled = true
      if (hlsRef.current) {
        hlsRef.current.destroy()
        hlsRef.current = null
      }
    }
  }, [movie.id])

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div className="modal-head">
          <h3>{movie.title}</h3>
          <button className="modal-close" onClick={onClose}>✕</button>
        </div>

        {status && (
          <div className={`form-msg ${errored ? 'error' : 'info'}`} style={{ margin: '14px 18px 0' }}>
            {status}
          </div>
        )}

        <video ref={videoRef} className="video-frame" controls autoPlay />

        {streamInfo && (
          <div className="modal-info">
            <span><b>Movie ID:</b> {streamInfo.movieId}</span>
            <span><b>Quality:</b> {streamInfo.quality}</span>
            <span><b>URL expires in:</b> {streamInfo.expiredInMinutes}m</span>
          </div>
        )}
      </div>
    </div>
  )
}
