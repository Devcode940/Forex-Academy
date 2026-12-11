# Forex Academy - Phase 1 Requirements & Data Models

## 1. Product Scope & User Journeys
- **Student Journey**: Register account -> Subscribe to All-Access membership -> Browse course library -> Learn via video/PDF/text lessons -> Practice with quizzes -> Ask AI Tutor via RAG.
- **Administrator Journey**: Upload educational materials -> Automatic background AI extraction & summarization -> Review AI-generated lesson outline & quiz questions -> Edit and approve -> Publish to course catalog.

## 2. Core Relational Data Models
1. **profiles**: User identity, full name, avatar URL, created_at.
2. **roles**: RBAC definitions (`student`, `admin`, `super_admin`).
3. **courses**: Course metadata, level, category, duration, published status.
4. **modules**: Groupings within courses.
5. **lessons**: Individual video/text/PDF learning units.
6. **media_assets**: Uploaded files, original filename, storage URL, processing status.
7. **ai_processing_jobs**: Background AI jobs tracking Gemini analysis state.
8. **subscriptions**: Monthly and annual billing, renewal dates, entitlement status.
9. **quiz_questions & quiz_attempts**: Assessment data and scoring history.
10. **lesson_progress & bookmarks**: Student progress persistence.
