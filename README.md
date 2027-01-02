# Lexora — The Master English–Bangla Dictionary

**Discover Words. Master Language.**  
Language direction: **English ↔ বাংলা**  
**Developed By : Abir Arafat Chawdhury**

Offline-first Android dictionary built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Bundled SQLite (3.46+) + FTS5** across three dedicated read-only databases (`dictionary.db`, `lexora.db`, and `prepositions.db`) plus an isolated user study database (`lexora_user.db`).

## Bundled Offline Dataset
- **`dictionary.db` (`332,567` words):** Complete A–Z English–Bangla dictionary with phonetic IPA, syllables, parts of speech, multiple Bengali & English senses, examples, synonyms, antonyms, word forms, phrasal verbs, idioms, and etymology.
- **`lexora.db` (`3,053` entries, Schema v2):**
  - Idioms: **789**
  - Phrasal Verbs: **2,227** (merged non-destructively from `phrasal_verbs_final.json` into `entry_senses`)
  - Proverbs: **20**
  - Phrases: **17**
- **`prepositions.db` (`717` entries, Schema v1):**
  - Appropriate Prepositions: **416**
  - Phrase Prepositions: **219**
  - Prepositions: **82**
- **Combined Offline Library:** **336,337** entries
- **Bengali FTS5 Tokenization:** Uses `unicode61 remove_diacritics 0 categories 'L* N* Co M*'` via `androidx.sqlite:sqlite-bundled` so Bengali combining vowel marks (কার/ফলা) remain intact as whole tokens.

## Key Features
- Instant offline English & বাংলা search with A–Z browsing, category filters, and Preposition subtype filters (`Appropriate`, `Preposition`, `Phrase Prep`)
- Expression of the Day & Word Spotlight cards
- Dedicated detail views for Words, Multi-Sense Idioms/Phrasal Verbs, and Prepositions with Text-to-Speech pronunciation (`UK`/`US`), copy, share, and interactive cross-links
- Separate user database (`lexora_user.db`) for bookmarks, viewing history, and recent search queries, preserved across app backups and database updates
- Light, Dark, and System themes + reading text size adjustment

## Database Build & Validation Pipeline
```bash
python3 tools/build_database.py
python3 tools/validate_database.py
python3 tools/build_prepositions_db.py
python3 tools/validate_prepositions_db.py
python3 tools/validate_dictionary_db.py --db app/src/main/assets/database/dictionary.db --expected-count 332567
```

## GitHub Release Workflow
`.github/workflows/build-apk.yml` validates all three SQLite databases, runs Robolectric JVM unit/UI tests (`./gradlew :app:testDebugUnitTest`), builds the APK (signed release when keystore secrets are configured, with debug fallback), verifies APK asset integrity, and publishes `Lexora-v1.0.apk`.
