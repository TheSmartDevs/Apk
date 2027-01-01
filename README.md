# Lexora — The Master English–Bangla Dictionary

**Discover Words. Master Language.**  
Language direction: **English ↔ বাংলা**  
**Developed By : Abir 360**

Offline-first Android dictionary built with **Kotlin**, **Jetpack Compose (Material 3)**, and a versioned **SQLite + FTS5** database (`lexora.db`).

## Current Dataset Scope (v1)
- **932 verified expressions** (`idioms_v1`, zero fabricated entries)
  - Idioms: **789**
  - Phrasal Verbs: **106**
  - Proverbs: **20**
  - Phrases: **17**
- **1,864** usage examples and **932** similar expressions
- Full Bengali Unicode support (`Noto Sans Bengali`) + English (`Inter`)
- **Offline FTS5 full-text search** with safe SQL `LIKE` fallback

## Key Features
- Instant offline English & বাংলা search with category filters and A–Z browsing
- Expression of the Day spotlight
- Detailed view with Bengali & English meanings, other meanings, examples, similar expression jump, Text-to-Speech pronunciation, copy, and share
- Separate user database (`lexora_user.db`) for bookmarks and viewing history
- Light, Dark, and System themes + reading text size adjustment

## Database Pipeline
```bash
python3 tools/build_database.py
python3 tools/validate_database.py --db app/src/main/assets/database/lexora.db
```

## GitHub Release Workflow
`.github/workflows/build-apk.yml` validates the bundled SQLite database, builds `:app:assembleDebug`, and publishes `Lexora-v1.0.apk`.
