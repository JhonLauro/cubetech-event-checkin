import { useEffect, useRef, useState } from 'react'
import jsQR from 'jsqr'

// Opens the phone/laptop camera and scans QR codes directly.
// Pauses while `paused` is true (e.g. for ~2 seconds after a scan) then resumes automatically.
export default function QrScanner({ onScan, paused }) {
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

  return (
    <div className="scanner-card card">
      <div className="scanner-card__head">
        <div>
          <strong>Camera QR scanner</strong>
          <p className="muted small" style={{ margin: '2px 0 0' }}>
            Point at an attendee&apos;s QR ticket. Ready for the next scan after 2 seconds.
          </p>
        </div>
        <button
          type="button"
          className={`button button--small ${active ? 'button--secondary' : 'button--primary'}`}
          onClick={() => setActive((v) => !v)}
        >
          {active ? 'Stop camera' : 'Open camera'}
        </button>
      </div>

      {cameraError && (
        <p className="alert alert--warning" role="alert" style={{ marginTop: 12, marginBottom: 0 }}>
          {cameraError}
        </p>
      )}

      {active && (
        <div className="scanner-viewport">
          <video ref={videoRef} className="scanner-video" playsInline muted />
          <canvas ref={canvasRef} hidden />
          <div className="scanner-frame" aria-hidden="true" />
          {paused && (
            <div className="scanner-overlay" aria-live="polite">
              Next scan ready in a moment…
            </div>
          )}
        </div>
      )}
    </div>
  )
}
