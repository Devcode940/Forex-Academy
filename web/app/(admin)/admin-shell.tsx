'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { useState } from 'react'
import type { CurrentUser } from '@/lib/auth'

const NAV_ITEMS = [
  { href: '/', label: 'Overview & Dashboard' },
  { href: '/courses', label: 'Courses & Curriculum' },
  { href: '/media', label: 'Media Library & Uploads' },
  { href: '/ai-studio', label: 'AI Content Studio' },
  { href: '/users', label: 'Users & Roles' },
]

export default function AdminShell({
  children,
  user,
}: {
  children: React.ReactNode
  user: CurrentUser
}) {
  const pathname = usePathname()
  const [signingOut, setSigningOut] = useState(false)

  // Sign out through the server route so the auth cookies are cleared by the
  // same client that set them; a client-only signOut can leave a stale cookie
  // and bounce the user straight back into the CMS.
  async function signOut() {
    setSigningOut(true)
    try {
      await fetch('/auth/signout', { method: 'POST', credentials: 'same-origin' })
    } finally {
      window.location.assign('/login')
    }
  }

  return (
    <div className="flex h-screen overflow-hidden">
      <aside className="w-64 bg-surfaceNavy border-r border-cardNavy flex flex-col">
        <div className="p-6 border-b border-cardNavy">
          <h1 className="text-xl font-bold text-primaryGold">Forex Academy</h1>
          <p className="text-xs text-slate-400 mt-1">Admin CMS & AI Studio</p>
        </div>
        <nav className="flex-1 p-4 space-y-2">
          {NAV_ITEMS.map((item) => {
            const active = item.href === '/' ? pathname === '/' : pathname.startsWith(item.href)
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`flex items-center gap-3 px-4 py-3 rounded-lg transition ${
                  active
                    ? 'bg-cardNavy text-primaryGold font-medium'
                    : 'text-slate-300 hover:bg-cardNavy hover:text-white'
                }`}
              >
                {item.label}
              </Link>
            )
          })}
        </nav>
        <div className="p-4 border-t border-cardNavy space-y-3">
          <p className="text-xs text-slate-400">
            Signed in as <span className="text-slate-200">{user.fullName || user.email || user.id}</span>
          </p>
          <p className="text-[11px] text-slate-500 uppercase tracking-wide">{user.role}</p>
          <button
            type="button"
            onClick={signOut}
            disabled={signingOut}
            className="w-full text-left text-xs text-slate-300 hover:text-white disabled:opacity-60"
          >
            {signingOut ? 'Signing out…' : 'Sign out'}
          </button>
        </div>
      </aside>
      <main className="flex-1 overflow-y-auto bg-darkNavy p-8">{children}</main>
    </div>
  )
}
