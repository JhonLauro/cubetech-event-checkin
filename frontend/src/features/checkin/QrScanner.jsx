import { useEffect, useRef, useState } from 'react'
import jsQR from 'jsqr'

// Opens the phone/laptop camera and scans QR codes directly.
// Pauses while `paused` is true (e.g. for ~2 seconds after a scan) then resumes automatically.
export default function QrScanner({ onScan, paused, soundEnabled, onToggleSound }) {
  const [active, setActive] = useState(false)
  const [cameraError, setCameraError] = useState(null)
  const videoRef = useRef(null)
  const canvasRef = useRef(null)
  const onScanRef = useRef(onScan)
  const pausedRef = useRef(paused)

  useEffect(() => {
    onScanRef.current = onScan
  }, [onScan])

  useEffect(() => {
    pausedRef.current = paused
  }, [paused])

  useEffect(() => {
    if (!active) return

    let cancelled = false
    let stream = null
    let rafId = null
    let lastScanAt = 0

    async function startCamera() {
      setCameraError(null)
      if (!navigator.mediaDevices?.getUserMedia) {
        setCameraError('Camera access is not supported in this browser. Use manual entry below.')
        setActive(false)
        return
      }

      try {
        stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: 'environment' } },
          audio: false,
        })
      } catch (err) {
        if (cancelled) return
        const msg = err?.name === 'NotAllowedError'
          ? 'Camera permission was blocked. Allow camera access or use manual entry below.'
          : 'Could not open a camera on this device. Use manual entry below.'
        setCameraError(msg)
        setActive(false)
        return
      }

      if (cancelled) {
        stream.getTracks().forEach((t) => t.stop())
        return
      }

      const video = videoRef.current
      if (!video) return
      video.srcObject = stream
      await video.play().catch(() => {})

      const scanFrame = (now) => {
        if (cancelled) return
        if (!pausedRef.current && video.readyState === video.HAVE_ENOUGH_DATA && now - lastScanAt >= 120) {
          lastScanAt = now
          const canvas = canvasRef.current
          if (canvas && video.videoWidth > 0 && video.videoHeight > 0) {
            canvas.width = video.videoWidth
            canvas.height = video.videoHeight
            const ctx = canvas.getContext('2d', { willReadFrequently: true })
            ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
            const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height)
            const decoded = jsQR(imageData.data, imageData.width, imageData.height, {
              inversionAttempts: 'dontInvert',
            })
            if (decoded?.data?.trim()) {
              onScanRef.current(decoded.data.trim())
            }
          }
        }
        rafId = requestAnimationFrame(scanFrame)
      }

      rafId = requestAnimationFrame(scanFrame)
    }

    startCamera()

    return () => {
      cancelled = true
      if (rafId) cancelAnimationFrame(rafId)
      if (stream) stream.getTracks().forEach((t) => t.stop())
    }
  }, [active])

  const statusTone = !active ? 'standby' : paused ? 'paused' : 'live'
  const statusLabel = !active ? 'Standby' : paused ? 'Next scan in 2s' : 'Live scanning'

  return (
    <div className="scanner-card card">
      <div className="scanner-card__head">
        <div>
          <div className="scanner-card__title-row">
            <strong>Camera QR scanner</strong>
            <span className={`scanner-status scanner-status--${statusTone}`}>
              <span className={`scanner-status__dot${statusTone === 'live' ? ' scanner-status__dot--pulse' : ''}`} aria-hidden="true" />
              {statusLabel}
            </span>
          </div>
          <p className="muted small" style={{ margin: '2px 0 0' }}>
            Scan an attendee&apos;s QR ticket directly at the door.
          </p>
        </div>
        <div className="button-row">
          <button
            type="button"
            className="button button--secondary button--small"
            onClick={onToggleSound}
            aria-pressed={soundEnabled}
          >
            {soundEnabled ? 'Sound on' : 'Muted'}
          </button>
          {active && (
            <button
              type="button"
              className="button button--secondary button--small"
              onClick={() => setActive(false)}
            >
              Stop camera
            </button>
          )}
        </div>
      </div>

      {cameraError && (
        <p className="alert alert--warning" role="alert" style={{ marginTop: 12, marginBottom: 0 }}>
          {cameraError}
        </p>
      )}

      {!active ? (
        <div className="scanner-idle">
          <div className="scanner-idle__icon" aria-hidden="true">
            <svg viewBox="0 0 40 40" width="36" height="36" fill="none">
              <path d="M5 13V9a4 4 0 0 1 4-4h4M27 5h4a4 4 0 0 1 4 4v4M35 27v4a4 4 0 0 1-4 4h-4M13 35H9a4 4 0 0 1-4-4v-4" stroke="#0f766e" strokeWidth="2.5" strokeLinecap="round" />
              <rect x="12" y="12" width="6" height="6" rx="1.2" fill="#0f766e" />
              <rect x="22" y="12" width="6" height="6" rx="1.2" fill="#0f766e" />
              <rect x="12" y="22" width="6" height="6" rx="1.2" fill="#0f766e" />
              <rect x="22" y="22" width="6" height="6" rx="1.2" fill="#d97706" />
            </svg>
          </div>
          <p className="scanner-idle__text">
            Uses your rear camera on phones or webcam on laptops. Automatically resets 2 seconds after each scan.
          </p>
          <button
            type="button"
            className="button button--primary"
            onClick={() => setActive(true)}
          >
            Open camera scanner
          </button>
        </div>
      ) : (
        <div className="scanner-viewport">
          <video ref={videoRef} className="scanner-video" playsInline muted />
          <canvas ref={canvasRef} hidden />
          <div className="scanner-corners" aria-hidden="true">
            <span className="scanner-corner scanner-corner--tl" />
            <span className="scanner-corner scanner-corner--tr" />
            <span className="scanner-corner scanner-corner--bl" />
            <span className="scanner-corner scanner-corner--br" />
            {!paused && <span className="scanner-laser" />}
          </div>
          {paused ? (
            <div className="scanner-overlay" aria-live="polite">
              <div className="scanner-cooldown">
                <span>Next scan ready in 2s…</span>
                <div className="scanner-cooldown__track" aria-hidden="true">
                  <div className="scanner-cooldown__bar" />
                </div>
              </div>
            </div>
          ) : (
            <div className="scanner-hint" aria-hidden="true">
              Align QR code inside the frame
            </div>
          )}
        </div>
      )}
    </div>
  )
}
