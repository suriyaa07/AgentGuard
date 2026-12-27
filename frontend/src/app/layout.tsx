import '@fontsource-variable/dm-sans'
import './style.css'
import type { ReactNode } from 'react'

export const metadata = {
  title: 'AgentGuard · Policy sandbox',
  description: 'Check tool permissions and review support agent decisions.',
}

export default function Layout({ children }: { children: ReactNode }) {
  return <html lang="en"><body>{children}</body></html>
}
