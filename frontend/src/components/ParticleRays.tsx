import { useEffect, useRef } from 'react'

type Dot = { angle: number; distance: number; speed: number; size: number; alpha: number }

export default function ParticleRays() {
  const canvasRef = useRef<HTMLCanvasElement>(null)

  useEffect(() => {
    const canvas = canvasRef.current
    const ctx = canvas?.getContext('2d')
    if (!canvas || !ctx) return
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    const dots: Dot[] = []
    let width = 0
    let height = 0
    let frame = 0
    let animation = 0

    const resize = () => {
      const rect = canvas.getBoundingClientRect()
      width = rect.width
      height = rect.height
      const dpr = Math.min(window.devicePixelRatio || 1, 1.5)
      canvas.width = Math.round(width * dpr)
      canvas.height = Math.round(height * dpr)
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
      if (!dots.length) {
        const count = reducedMotion ? 160 : Math.min(850, Math.floor(width * height / 1400))
        for (let i = 0; i < count; i++) dots.push({
          angle: Math.random() * Math.PI * 2,
          distance: Math.random() * Math.max(width, height) * 0.7,
          speed: 0.15 + Math.random() * 0.4,
          size: 0.5 + Math.random() * 1.1,
          alpha: 0.15 + Math.random() * 0.5,
        })
      }
    }

    const draw = () => {
      frame++
      ctx.clearRect(0, 0, width, height)
      const cx = width * 0.5
      const cy = height * 0.52
      const reach = Math.hypot(width, height) * 0.72
      const glow = ctx.createRadialGradient(cx, cy, 0, cx, cy, reach)
      glow.addColorStop(0, 'rgba(51, 224, 143, 0.12)')
      glow.addColorStop(0.5, 'rgba(22, 125, 77, 0.05)')
      glow.addColorStop(1, 'rgba(5, 18, 11, 0)')
      ctx.fillStyle = glow
      ctx.fillRect(0, 0, width, height)

      for (let ray = 0; ray < 30; ray++) {
        const angle = ray / 30 * Math.PI * 2 + frame * (reducedMotion ? 0 : 0.0006)
        ctx.beginPath()
        ctx.moveTo(cx, cy)
        ctx.lineTo(cx + Math.cos(angle) * reach, cy + Math.sin(angle) * reach * 0.7)
        ctx.strokeStyle = 'rgba(87, 239, 163, 0.035)'
        ctx.lineWidth = 1
        ctx.stroke()
      }

      for (const dot of dots) {
        if (!reducedMotion) {
          dot.distance += dot.speed
          if (dot.distance > reach) dot.distance = Math.random() * 18
        }
        const x = cx + Math.cos(dot.angle) * dot.distance
        const y = cy + Math.sin(dot.angle) * dot.distance * 0.7
        const fade = Math.min(1, dot.distance / 55) * Math.max(0.1, 1 - dot.distance / (reach * 1.1))
        ctx.beginPath()
        ctx.arc(x, y, dot.size, 0, Math.PI * 2)
        ctx.fillStyle = 'rgba(132, 255, 193, ' + (dot.alpha * fade) + ')'
        ctx.fill()
      }
      if (!reducedMotion) animation = window.requestAnimationFrame(draw)
    }

    resize()
    draw()
    if (!reducedMotion) window.addEventListener('resize', resize)
    return () => {
      window.cancelAnimationFrame(animation)
      window.removeEventListener('resize', resize)
    }
  }, [])

  return <canvas ref={canvasRef} className="particle-rays" aria-hidden="true" />
}
