# Forex Academy - System Architecture Blueprint

## 1. Executive Summary
Forex Academy is a multimedia-first, production-grade Forex education platform designed to ingest educational materials (videos, PDFs, trading charts, strategy documents), analyze them using Gemini AI, structure them into professional courses, and deliver them to students across native Android and web applications with secure subscription management.

## 2. High-Level Architecture
- **Client Tier**:
  - **Native Android App**: Jetpack Compose, Material 3, AndroidX Media3 (video), WorkManager (background uploads), Firebase AI Logic SDK (`Firebase.ai`).
  - **Web Application**: Next.js 15, TypeScript, Tailwind CSS, responsive accessible UI.
- **Backend & Database Tier**:
  - **Supabase**: PostgreSQL 16 relational database with Row Level Security (RLS) policies.
  - **Supabase Auth**: Secure JWT authentication supporting Google OAuth, email/password, and role-based access control (Student, Administrator, Super Administrator).
  - **Supabase Storage / Cloudflare R2**: Secure object storage for original high-resolution educational assets, videos, and PDFs with short-lived signed URLs.
- **AI Processing Engine**:
  - **Google Gemini API** (`gemini-4-hydrogen` with automatic failover to `gemini-3.5-flash-lite` via Firebase AI Logic) for multimodal content extraction, video transcription summarization, chart annotation analysis, quiz generation, and RAG-powered AI tutoring.

## 3. Data Flow & Security Model
- **Zero-Trust Access Control**: All database tables are protected by Supabase RLS policies ensuring students can only read published course content and their own profile/progress data, while administrators manage content publishing.
- **Signed URLs**: Private media assets are served via expiring signed URLs to prevent unauthorized downloading or content scraping.
