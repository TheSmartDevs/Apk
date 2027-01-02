# Lexora — The Master English–Bangla Dictionary

**Discover Words. Master Language.**  
Language direction: **English ↔ বাংলা**  
**Owner & Developer:** Abir Arafat Chawdhury

Offline-first Android dictionary built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Bundled SQLite (3.46+) + FTS5** across three dedicated read-only databases (`dictionary.db`, `lexora.db`, and `prepositions.db`) plus an isolated user study database (`lexora_user.db`).

## Repository Structure

```text
data/
  database/
    dictionary.db.gz.part00 # Split zero-LFS gzipped 332,567-word dictionary (20 MB)
    dictionary.db.gz.part01 # Split zero-LFS gzipped 332,567-word dictionary (20 MB)
    dictionary.db.gz.part02 # Split zero-LFS gzipped 332,567-word dictionary (16 MB)
    lexora.db               # Canonical idioms, phrasal verbs, proverbs & phrases (~3.6 MB)
    prepositions.db         # Canonical prepositions database (~744 KB)
  idioms.json
  phrasal_verbs_final.json
  final_prepositions.json
tools/                     # Deterministic database builders, FTS5 upgraders & validators
app/                       # Android application (Kotlin + Jetpack Compose + Material 3)
  src/main/assets/database/ # Auto-populated at build time by Gradle `prepareOfflineDatabases`
.github/workflows/         # Automated local-DB validation, Robolectric test & APK build workflow
```

## Bundled Offline Dataset
- **`dictionary.db` (`332,567` words):** Complete A–Z English–Bangla dictionary with phonetic IPA, syllables, parts of speech, multiple Bengali & English senses, examples, synonyms, antonyms, word forms, phrasal verbs, idioms, and etymology.
- **`lexora.db` (`3,053` entries, Schema v2):**
  - Idioms: **789**
  - Phrasal Verbs: **2,227** (merged non-destructively from `data/phrasal_verbs_final.json` into `entry_senses`)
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
- Expression of the Day & Word Spotlight cards with toggleable Daily Vocabulary & Search Suggestions
- Dedicated detail views for Words, Multi-Sense Idioms/Phrasal Verbs, and Prepositions with UK/US Text-to-Speech pronunciation, Auto Pronunciation, Example Highlighting, Haptic Feedback, copy, share, and interactive cross-links
- Redesigned **Saved Entries** screen with segmented **Bookmarks**, **History**, and **Favorites** tabs, real counts, and per-tab Clear All confirmation
- Redesigned **Settings** screen with System/Light/Dark visual theme previews, Compact/Normal/Large text size, US/UK accent + live TTS preview, Study Experience 2×3 toggle grid, live Study Data stats, Offline Library integrity checker, Notifications, Privacy & Backup, and Developer About profile
- Separate user database (`lexora_user.db`, Schema v4) preserving bookmarks, favorites, viewing history, and recent search queries across app backups and database updates

## Local Database Build & Validation Pipeline

Canonical databases live in `data/database/`. To avoid Git LFS pointer issues and keep every repository file under 25 MB, the gzipped 56 MB dictionary archive is stored as three plain binary chunks (`dictionary.db.gz.part00`–`part02`). Gradle's `prepareOfflineDatabases` task automatically copies `lexora.db` and `prepositions.db` and reassembles + decompresses `dictionary.db.gz.part*` (or a single `dictionary.db.gz`) into `app/src/main/assets/database/` during `preBuild`.

```bash
# Rebuild and validate local databases
python3 tools/build_database.py
python3 tools/validate_database.py
python3 tools/build_prepositions_db.py
python3 tools/validate_prepositions_db.py

# Reassemble dictionary.db and validate (handled automatically by Gradle during APK builds)
cat data/database/dictionary.db.gz.part* | gunzip -c > app/src/main/assets/database/dictionary.db
python3 tools/validate_dictionary_db.py --db app/src/main/assets/database/dictionary.db --expected-count 332567

# Verify canonical archive SHA-256 checksum
cat data/database/dictionary.db.gz.part* | sha256sum
sha256sum data/database/lexora.db data/database/prepositions.db
```

## Build & CI Workflow
`.github/workflows/build-apk.yml` resolves `dictionary.db` automatically in priority order: local `data/database/dictionary.db.gz`, split zero-LFS chunks (`data/database/dictionary.db.gz.part*`), local raw `dictionary.db`, pre-populated asset DB, the repository's `dictionary-data` GitHub Release, and an authoritative release fallback. It then validates all three SQLite databases, runs Robolectric JVM unit/UI tests (`./gradlew :app:testDebugUnitTest`), builds the APK (signed release when keystore secrets are configured, with debug fallback), verifies APK asset integrity, and publishes `Lexora-v1.0.apk`.
