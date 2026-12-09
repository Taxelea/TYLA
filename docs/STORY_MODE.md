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

31 offline daily entries rotate by IST calendar date, including two brief attributable excerpts. All other entries are original anime-inspired motivational writing (not actual anime dialogue). Achievement messages use the same attributed excerpts for First Flame and Trial Veteran, and original Inari dialogue otherwise.
- Genji Kamogawa, Hajime no Ippo (English translation excerpt), Round 378: https://ippo.fandom.com/wiki/Chapter_378 ; translation context https://discover.run-digital.com/quartz/en/people/morikawa/
- Monkey D. Luffy, One Piece: https://the-one-piece.net/en/ (official anime site).

Anime titles and characters belong to their respective rights holders; this fan-inspired study app is unofficial. Do not copy anime imagery or soundtrack into the project. The official TAXELEA logo is created by Taxelea; companion art and source code are AI-generated for the owner.

## Compatibility

Same package ID and SQLite workspace filename/schema version as V2. Story progress uses existing academic data, so existing records can count toward XP. Theme and motion settings are optional fields in the existing JSON workspace and backup format; old V2 backup files continue to work. If APK signing keys differ, export academic history first, uninstall old APK only after confirming backup, install V3, then restore. No release key is committed. Native reminder/allowlist/app-wise settings are not backed up by this feature.
