import type { ReactNode } from 'react'

export function ExternalLink({ href, children }: { href: string; children: ReactNode }) {
  const url = URL.canParse(href) ? new URL(href) : null
  if (!url || !['https:', 'http:'].includes(url.protocol) || url.username || url.password) {
    return <span>{children}</span>
  }
  return (
    <a href={url.href} target="_blank" rel="noopener noreferrer">
      <span>{children}</span>
      <span className="external-link-icon" aria-hidden="true">↗</span>
      <span className="visually-hidden"> (새 탭에서 열기)</span>
    </a>
  )
}
