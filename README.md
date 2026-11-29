# Hifz Companion — Quran memorization app (Android)

Native Android app (Kotlin + Jetpack Compose) for memorizing the Quran, with Malayalam meaning.

## Features

- **All 114 surahs** in Uthmani script, using the bundled Amiri Quran font
- **Malayalam meaning** for every ayah (Cheriyamundam Abdul Hameed & Kunhi Mohammed Parappoor)
- **Word-by-word**: every Arabic word with its meaning (English) and optional transliteration. Tap a word to hear it pronounced.
- **Recitation**
  - **Muhammad Taha Al Junaid**: full-surah recordings (64 surahs, including Juz 'Amma, Al-Mulk, Al-Kahf, Ar-Rahman, Al-Waqi'ah, Al-Baqarah). Includes **A–B loop** so you can repeat any passage.
  - **Ayah-by-ayah reciters** (Alafasy, Husary, Maher Al Muaiqly, Basfar). Pick an ayah range, repeat each ayah ×1/3/5/7/10/20 and loop the range.
  - The surah list shows a 🎧 icon on surahs that have Taha Al Junaid audio.
- **Hide-text test mode** (eye icon): recite from memory with a first-word hint, then tap to check.
- **Memorization tracker**: mark ayahs or ranges as memorized. Progress bars on every surah.
- **Daily revision** with spaced repetition (1 → 3 → 7 → 14 → 30 → 60 → 120 days). "Needs work" brings the ayah back tomorrow.
- Works offline for any surah you've opened once (audio still needs internet).

## Get the APK on your phone (no Android Studio needed)

1. Create a free GitHub account, then make a **new repository**.
2. Upload all the files in this folder (keep the folder structure, including `.github/`).
   If the `.github` folder doesn't upload (some browsers skip hidden folders), use **Add file → Create new file**, name it `.github/workflows/build-apk.yml`, and paste in the contents of that file.
3. Open the **Actions** tab. The "Build APK" workflow runs automatically and takes about 5–8 minutes.
4. When it finishes, open the run and download **HifzCompanion-apk** (a zip containing `app-debug.apk`).
5. Copy the APK to your phone and open it. Allow "Install unknown apps" when Android asks.

## Or build it with Android Studio

Open this folder in Android Studio, wait for Gradle sync, then click **Run ▶** with your phone connected (USB debugging on). You can also use **Build → Build APK(s)**.

## Adding Malayalam word-by-word (optional)

There's no free, openly licensed Malayalam word-by-word dataset available today, so word meanings are shown in English.
If you get permission from a publisher, save their data as:

```
app/src/main/assets/wbw_ml.json
```

Use this format (one list per ayah, in word order):

```json
{
  "1:1": ["<meaning of word 1>", "<meaning of word 2>", "<meaning of word 3>", "<meaning of word 4>"],
  "1:2": ["<meaning of word 1>", "..."]
}
```

Rebuild the app. Malayalam will then appear under each Arabic word, with English kept as a smaller second line.

## Data sources

- Arabic text and Malayalam translation: [alquran.cloud](https://alquran.cloud) (`quran-uthmani`, `ml.abdulhameed`)
- Word-by-word meanings, transliteration and word audio: [Quran.com API](https://api.quran.com)
- Ayah-by-ayah recitation: alquran.cloud audio editions
- Muhammad Taha Al Junaid: [Quran Central](https://qurancentral.com/audio/muhammad-taha-al-junaid/) podcast feed
- Font: Amiri Quran, SIL Open Font License (see `assets/AMIRI_FONT_LICENSE.txt`)

## Project layout

```
app/src/main/java/com/navaf/hifz/
  MainActivity.kt          navigation
  data/QuranRepository.kt  API calls + offline cache
  data/ProgressStore.kt    memorized ayahs, spaced repetition, settings
  data/Models.kt           data classes + reciter list
  audio/HifzPlayer.kt      ayah repeat engine + full-surah A–B loop
  ui/HomeScreen.kt         surah list, progress, search
  ui/SurahScreen.kt        reader, word-by-word, player bar, settings
  ui/RevisionScreen.kt     daily revision
```
