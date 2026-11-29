import { useEffect, useState } from 'react'
import QRCode from 'qrcode'

// Renders `value` (the ticket code) as a QR image. Error correction "M" scans
// reliably from a phone screen at the door.
export default function QrCode({ value, size = 240 }) {
  const [src, setSrc] = useState(null)

  useEffect(() => {
    let active = true
    QRCode.toDataURL(value, { width: size, margin: 2, errorCorrectionLevel: 'M' })
      .then((url) => active && setSrc(url))
      .catch(() => active && setSrc(null))
    return () => {
      active = false
    }
  }, [value, size])

  if (!src) return <div className="qr qr--loading" style={{ width: size, height: size }} />
  return <img className="qr" src={src} width={size} height={size} alt={`QR code for ticket ${value}`} />
}
