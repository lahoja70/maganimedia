# Maganimedia App (Animations News)

Android news and magazine application focused on animation, releases, and editorial feeds, built on top of the AndroLite base (`codecanyon-TOlTvRfy-androlite` / `MaganimediaApp`) and integrated with a Blogger/RSS backend (`maganimedia.blogspot.com`).

## Overview

Maganimedia delivers animation news, featured cards, hero slides, category/label filtering, post detail views, comments, favorites, localization support, and in-app utilities (privacy policy, feedback, sharing, and navigation).

### Key Project Structure (from `MaganimediaApp`)

- `app/src/main/java/com/edensilvestre/maganimedia/`
  - `activity/MainActivity.java` — Main navigation and app shell.
  - `adapters/PostAdapters.java` — RecyclerView/list adapters for feeds and cards.
  - `fragments/FeedFragment.java` & `PostDetailFragment.java` — Feed browsing and article/post detail views.
  - `rss/BloggerRssParser.java`, `BloggerRssRepository.java`, `Comment.java`, `Post.java` — Blogger RSS parsing, data loading, and post/comment models.
  - `utils/LocaleHelper.java` — Locale and language switching support.
- `app/src/main/res/`
  - `layout/` — Feed, detail, hero slide, featured/strip/related cards, comment rows, and navigation header layouts.
  - `drawable/` — Pills, badges, placeholders, icons, and playback graphics.
  - `values/` & `values-en/` — Colors, strings, and styles.
- `app/src/main/assets/privarcypolicy.txt` — Bundled privacy policy text.
- `gradlew` — Gradle wrapper for local and CI builds.

## Repository & CI/CD Notes

- **Primary GitHub Repository:** `https://github.com/lahoja70/maganimedia.git` (branch `main`, initialized with SHA-1 object format and rooted at `MaganimediaApp` so the Android project sits at the repository root).
- **Previous GitLab Reference:** `maganimedia-app-animation-news-version-2` (project ID `90950211`, used during earlier migration/branching experiments such as `release/maganimedia-v2`).
- **Large Artifacts (>100 MiB):** Exclude release bundles (`.aab`), archives (`.zip`), APKs, PDFs, local SDK paths (`local.properties`), and build outputs via `.gitignore`. Distribute signed `.aab` / release binaries via GitHub Releases, GitLab Releases, or Google Play Console rather than committing them to Git.
- **CI/CD (Bitrise / GitHub Actions):**
  - Point build steps to the repository root (since `MaganimediaApp` is now the root).
  - Configure signing keystores, environment secrets, and SSH/deploy keys via CI secret stores—never embed personal access tokens (`glpat-...` or GitHub PATs) in URLs, scripts, or docs.

## Local Setup

1. Open the repository root in Android Studio (or run Gradle from the root directory).
2. Add your local `local.properties` (ignored by Git) with the Android SDK path.
3. Build debug/release artifacts using `./gradlew` (or `.\gradlew.bat` on Windows).
