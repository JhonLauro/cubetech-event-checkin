// Lightweight Web Audio API chimes for door check-in outcomes (zero external audio files).
let sharedCtx = null

function getContext() {
  if (typeof window === 'undefined') return null
  const Ctor = window.AudioContext || window.webkitAudioContext
  if (!Ctor) return null
  if (!sharedCtx) sharedCtx = new Ctor()
  if (sharedCtx.state === 'suspended') sharedCtx.resume().catch(() => {})
  return sharedCtx
}

function beep(ctx, freq, startOffset, duration, type = 'sine', gainPeak = 0.14) {
  const osc = ctx.createOscillator()
  const gain = ctx.createGain()
  osc.type = type
  osc.frequency.setValueAtTime(freq, ctx.currentTime + startOffset)
  gain.gain.setValueAtTime(0.001, ctx.currentTime + startOffset)
  gain.gain.exponentialRampToValueAtTime(gainPeak, ctx.currentTime + startOffset + 0.015)
  gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + startOffset + duration)
  osc.connect(gain)
  gain.connect(ctx.destination)
  osc.start(ctx.currentTime + startOffset)
  osc.stop(ctx.currentTime + startOffset + duration + 0.02)
}

export function playScanTone(outcome) {
  try {
    const ctx = getContext()
    if (!ctx) return
    if (outcome === 'CHECKED_IN') {
      beep(ctx, 587.33, 0, 0.11, 'sine', 0.14)
      beep(ctx, 880, 0.11, 0.15, 'sine', 0.16)
    } else if (outcome === 'ALREADY_CHECKED_IN') {
      beep(ctx, 440, 0, 0.09, 'triangle', 0.13)
      beep(ctx, 440, 0.12, 0.09, 'triangle', 0.13)
    } else {
      beep(ctx, 220, 0, 0.13, 'sawtooth', 0.09)
      beep(ctx, 180, 0.14, 0.16, 'sawtooth', 0.09)
    }
  } catch {
    // Ignore audio errors on restricted devices
  }
}
