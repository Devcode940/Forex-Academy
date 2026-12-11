import './globals.css'
import type { Metadata } from 'next'

export const metadata: Metadata = {
  title: 'Forex Academy Admin CMS',
  description: 'Administrator dashboard for managing media uploads and reviewing AI-generated lessons',
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="en">
      <body className="bg-darkNavy text-white min-h-screen">
        <div className="flex h-screen overflow-hidden">
          {/* Sidebar */}
          <aside className="w-64 bg-surfaceNavy border-r border-cardNavy flex flex-col">
            <div className="p-6 border-b border-cardNavy">
              <h1 className="text-xl font-bold text-primaryGold">Forex Academy</h1>
              <p className="text-xs text-slate-400 mt-1">Admin CMS & AI Studio</p>
            </div>
            <nav className="flex-1 p-4 space-y-2">
              <a href="/" className="flex items-center gap-3 px-4 py-3 rounded-lg bg-cardNavy text-primaryGold font-medium">
                Overview & Dashboard
              </a>
              <a href="/media" className="flex items-center gap-3 px-4 py-3 rounded-lg text-slate-300 hover:bg-cardNavy hover:text-white transition">
                Media Library & Uploads
              </a>
              <a href="/ai-studio" className="flex items-center gap-3 px-4 py-3 rounded-lg text-slate-300 hover:bg-cardNavy hover:text-white transition">
                AI Content Studio
              </a>
            </nav>
            <div className="p-4 border-t border-cardNavy text-xs text-slate-400">
              Admin: Super Administrator
            </div>
          </aside>
          {/* Main Content Area */}
          <main className="flex-1 overflow-y-auto bg-darkNavy p-8">
            {children}
          </main>
        </div>
      </body>
    </html>
  )
}
