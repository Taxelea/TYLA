# Inari Chronicles — V3 game design

Original fictional setting: a forgotten shrine's Lantern Archive has gone dark. Hikari, an original kitsune companion, accompanies the student through five chapters. No fictional progress replaces real academic records. Rank thresholds are the user's original Acolyte 0, Fox Cub 500, Kitsune 1000, Shrine Guard 1500 and Nine-Tails 2000 XP. Levels continue every 500 XP after Nine-Tails; the title remains. Coins are cosmetic cumulative points (floor XP/5), not spendable currency. Five rank aura variants use the same original generated six-frame animated companion art; static alternatives are provided for reduced motion. Artwork is not anime franchise character artwork. The owner's existing Inari emblem remains unchanged.

## Deterministic reward rules

For each IST calendar date through today:
- 1 XP per logged question, maximum 200/day.
- 1 XP per complete 5 minutes of unioned verified focus time, maximum 288/day. Manual time is excluded.
- 20 XP per unique completed timetable occurrence, maximum 12/day.
- 100 XP per recorded mock, maximum 2/day.

Total XP is derived from lifetime records stored in the existing SQLite workspace (not just the visible 365-day heatmap). Edits, deletions and unmarking recalculate XP, badges and rank, so repeated taps and duplicate IDs cannot compound rewards. Records are self-reported where applicable; no claim of cheat-proof verification. The story is offline and requires no account or backend. Daily quests use installed timetable/custom goals or fallback 25 minutes/50 questions where no schedule exists; zero target means not scheduled. Weekly trial uses Monday–Sunday starter targets 150 verified minutes, 250 questions and one mock, distinct from the optional full SSC CGL timetable. No missed-day penalty or monetary rewards.

Ten achievement criteria: first measured minute, 7/30-day longest streak, 1000 questions, 100 focus hours, Tier I mock 150+, ten mocks, ten reviewed mistakes, 50 completed slots, Nine-Tails. Badges unlock from saved records, not random values. New ranks/badges surface in-app messages after record refresh. Rank chapters remain readable while their threshold is met; no irreversible reward flags. Native notifications remain configurable; daily wisdom rotates on app load/refresh, not a separate automatically delivered anime quote notification.

## Wisdom sources and attribution

31 offline daily entries rotate by IST calendar date. Six are short attributed translations or publisher wording; the remainder are original motivational lines. Each attributed entry has a separate original study reflection, also displayed on its linked achievements. English translations differ by edition.
- Genji Kamogawa, Hajime no Ippo, Round 378: complete two-part thought about effort and uncertain reward. https://ippo.fandom.com/wiki/Chapter_378 ; https://ippo.fandom.com/wiki/Episode_20_%28Season_2%29
- Ippo Makunouchi, Hajime no Ippo, recurring central question; wording from Kodansha's series description: https://kmanga.kodansha.com/title/10071/episode/347587
- Marshall D. Teach (Blackbeard), One Piece, Ch. 225: publisher's English wording: https://mangaart.jp/works/OP_TP_010
- Kaido, One Piece, Ch. 1047: English translation variant, not claimed to be official VIZ wording: https://captainmentertainment.com/2022/04/25/one-piece-chapter-1047-review/ ; chapter context https://onepiece.fandom.com/wiki/Chapter_1047
- Jinbe, One Piece, Ch. 590: publisher's English wording: https://mangaart.jp/works/OP_TP_012
- Roronoa Zoro, One Piece, Ch. 51 / Ep. 24: https://www.crunchyroll.com/pl/news/features/2025/5/12/one-piece-quotes

Achievement links: First Flame — Ippo; Seven Lanterns and Bell Ringer — Kamogawa; Iron Focus — Kaido; Trial Veteran — Zoro; Mirror Keeper — Jinbe; Nine-Tails — Blackbeard. Other messages are original. The interpretation of a villain's line is not an endorsement of their actions. Daily wisdom remains in-app, not a separate notification.

Anime titles and characters belong to their respective rights holders; this fan-inspired study app is unofficial. Do not copy anime imagery or soundtrack into the project. The official TAXELEA logo is created by Taxelea; companion art and source code are AI-generated for the owner.

## Compatibility

Same package ID and SQLite workspace filename/schema version as V2. Story progress uses existing academic data, so existing records can count toward XP. Theme and motion settings are optional fields in the existing JSON workspace and backup format; old V2 backup files continue to work. If APK signing keys differ, export academic history first, uninstall old APK only after confirming backup, install V3, then restore. No release key is committed. Native reminder/allowlist/app-wise settings are not backed up by this feature.

## V3.1 interface

The Flutter UI adapts the neutral surfaces, semantic borders, clear type hierarchy and mobile tabs of Vercel Geist: https://vercel.com/geist/introduction ; https://vercel.com/geist/colors ; https://vercel.com/geist/typography ; https://vercel.com/geist/tabs . No Vercel hosting or web framework is used. The chapter reader presents four original opening dialogue scenes; other unlocked chapters have narrative, dialogue and trial pages. Readers can replay scenes without granting XP. Quests and badges retain existing calculations. No remote assets or fonts added. Reader page position is not persisted.

## V3.2 — The Hollow Regent

Five distinct original AI-generated character portraits replace the previous aura-only variants in the live companion widget. Hikari's forms are Ember Cub (1 tail), Forest Scout (3), Mirror Mystic (5), Shrine Sentinel (7), Celestial Guardian (9). The numerical tail meter is canonical; stylized overlapping tails in illustrations may not all be individually visible. Existing thresholds remain 0/500/1000/1500/2000 XP. The evolution gallery previews every form, identifies current and locked stages, and rank increases reveal the newly unlocked portrait. Portraits use a subtle breathing zoom rather than individual limb animation; reduced-motion settings disable it. The five chapters now contain six dialogue scenes each, with the Hollow Regent as a fictional antagonist. Spirit abilities are narrative labels, not a separate combat mechanic. No changes to database, academic XP formula, backups, notifications, or logo. Existing data determines the currently unlocked form.
