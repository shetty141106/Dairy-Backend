import { useState } from 'react'
import type { FormEvent } from 'react'
import { motion } from 'framer-motion'
import { ArrowUpRight, Eye, EyeOff, Fingerprint, Leaf, LockKeyhole, ShieldCheck, Sparkles } from 'lucide-react'
import Scene from '../components/Scene'
import ParticleRays from '../components/ParticleRays'

type Props = { onLogin: (identifier: string, password: string) => Promise<void> }

export default function LoginPage({ onLogin }: Props) {
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError('')
    setLoading(true)
    try { await onLogin(identifier.trim(), password) }
    catch (err) {
      const responseMessage = (err as { response?: { data?: { message?: string; detail?: string } } })?.response?.data
      const message = responseMessage?.message || responseMessage?.detail || (err instanceof Error ? err.message : 'Unable to sign in. Please try again.')
      setError(message)
    } finally { setLoading(false) }
  }

  return (
    <main className="login-page">
      <ParticleRays />
      <div className="login-grain" />
      <div className="login-glow login-glow-one" />
      <div className="login-glow login-glow-two" />
      <header className="login-brand">
        <div className="brand-mark"><Leaf size={19} strokeWidth={2.4} /></div>
        <span>DAIRY<span className="brand-accent">OS</span></span>
        <span className="brand-divider" />
        <span className="brand-edition">OPERATIONS CLOUD</span>
      </header>

      <section className="login-stage">
        <motion.div className="login-copy" initial={{ opacity: 0, y: 28 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.9, ease: [0.2, 0.8, 0.2, 1] }}>
          <div className="eyebrow"><span className="pulse-dot" /> THE FUTURE OF DAIRY OPERATIONS</div>
          <h1>Every detail.<br /><span>In harmony.</span></h1>
          <p className="login-description">One intelligent space to orchestrate your entire dairy business — from the first delivery to the final ledger.</p>
          <div className="login-proof">
            <div className="proof-icon"><ShieldCheck size={17} /></div>
            <div><strong>One connected operation</strong><span>Secure access. Clear visibility. Total control.</span></div>
          </div>
          <div className="login-orbit-label"><Sparkles size={14} /> BUILT FOR WHAT'S NEXT</div>
        </motion.div>

        <motion.div className="login-visual" initial={{ opacity: 0, scale: 0.84, x: 22 }} animate={{ opacity: 1, scale: 1, x: 0 }} transition={{ duration: 1.1, delay: 0.12, ease: [0.16, 1, 0.3, 1] }}>
          <div className="visual-ring ring-one" /><div className="visual-ring ring-two" />
          <Scene />
          <div className="visual-caption"><span className="caption-line" /> INTELLIGENCE IN MOTION</div>
        </motion.div>

        <motion.section className="login-card" initial={{ opacity: 0, y: 34, rotateX: 5 }} animate={{ opacity: 1, y: 0, rotateX: 0 }} transition={{ duration: 0.8, delay: 0.2 }}>
          <div className="card-topline"><div className="card-icon"><Fingerprint size={21} /></div><span className="secure-label"><span /> SECURE PORTAL</span></div>
          <div className="card-heading"><span className="muted-kicker">WELCOME BACK</span><h2>Good to see you.</h2><p>Sign in to your workspace to continue.</p></div>
          <form onSubmit={submit}>
            <label htmlFor="identifier">EMAIL OR PHONE</label>
            <div className="field-wrap"><input id="identifier" autoComplete="username" value={identifier} onChange={e => setIdentifier(e.target.value)} placeholder="you@yourdairy.com" required /><ArrowUpRight size={16} /></div>
            <label htmlFor="password">PASSWORD</label>
            <div className="field-wrap"><LockKeyhole size={16} /><input id="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" value={password} onChange={e => setPassword(e.target.value)} placeholder="Enter your password" required minLength={1} /><button className="icon-button" type="button" onClick={() => setShowPassword(v => !v)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></div>
            {error && <div className="form-error" role="alert">{error}</div>}
            <button className="sign-in-button" type="submit" disabled={loading}>{loading ? <span className="button-spinner" /> : <>ENTER WORKSPACE <ArrowUpRight size={17} /></>}</button>
          </form>
          <div className="card-foot"><span><LockKeyhole size={12} /> SECURE AUTHENTICATED SESSION</span><span>DAIRYOS © 2026</span></div>
        </motion.section>
      </section>
      <footer className="login-footer"><span>THOUGHTFULLY DESIGNED FOR MODERN DAIRIES</span><span>PRECISION MEETS POSSIBILITY <span className="footer-star">✳</span></span></footer>
    </main>
  )
}