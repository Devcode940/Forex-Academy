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
      <body className="bg-darkNavy text-white min-h-screen">{children}</body>
    </html>
  )
}
