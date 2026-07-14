# Chat backgrounds

16 minimalist chat wallpapers for the planned custom chat background feature.

- `svg/`: source files (1440×3200 viewBox). Edit these.
- `webp/`: rendered 1440×3200 WebP (q88), 13–65 KB each. Ship these.
- `contact_sheet.png`: preview of all 16.

| Theme | File | Idea |
|---|---|---|
| Generic | `generic_01_doodles` | Faint line doodles (chat bubbles, hearts, stars, paper planes) on sage |
| Generic | `generic_02_paper_dots` | Staggered dot grid on warm paper |
| Generic | `generic_03_calm_waves` | Pale sky fading into layered blue waves at the bottom |
| Generic | `generic_04_graphite` | Dark: faint geometric shapes on graphite |
| Romantic | `romantic_01_little_hearts` | Scattered outline and filled hearts on blush |
| Romantic | `romantic_02_two_paths` | Dark: two dotted paths from opposite corners meet in one heart |
| Christmas | `christmas_01_evergreen` | Dark: snowflakes, trees, stars and gifts on deep green |
| Christmas | `christmas_02_ornaments` | Baubles hanging from the top edge, light snow on cream |
| Diwali | `diwali_01_diya_glow` | Dark: a row of glowing diyas under a sparkling night sky |
| Diwali | `diwali_02_rangoli` | Faint rangoli mandala with marigold dots on saffron |
| Birthday | `birthday_01_confetti` | Pastel confetti on cream |
| Birthday | `birthday_02_balloons` | Bunting along the top, balloons drifting up from the bottom |
| Summer | `summer_01_horizon` | Soft sun, gulls and a turquoise sea on a peach sky |
| Winter | `winter_01_first_snow` | Falling snow, snowy hills and pines on ice blue |
| Rain | `rain_01_drizzle` | Dark: drizzle streaks, an umbrella and puddle ripples on slate |
| Night | `night_01_moonlit` | Dark: crescent moon, stars and mountain silhouettes on navy |

Big motifs sit at the top or bottom edges, so the middle, where most bubbles are, stays quiet.

## Recommended sizes (for sourcing custom backgrounds)

| Use | Size (px) | Aspect |
|---|---|---|
| **Master / bundled** (recommended) | **1440 × 3200** | 9:20 (QHD+ phones) |
| Minimum acceptable | 1080 × 2400 | 9:20 (FHD+ phones) |
| Tablets / foldables (inner screen) | 2560 × 2560 | 1:1, center-weighted |
| Seamless tile (pattern wallpapers) | 512 × 512 or 1024 × 1024 | 1:1, repeats |

- **Aspect:** modern Android phones are 19.5:9 to 21:9. A 9:20 image center-cropped (`ContentScale.Crop`) covers all of them with little loss. Keep key motifs inside a **center safe area of about 1260 × 2400** (inset roughly 6% left/right and 12% top/bottom). The toolbar, composer and keyboard cover the edges.
- **Format:** WebP (lossy, q80–90). Aim for 50–300 KB per bundled image, and stay under 500 KB.
- **Contrast:** keep the pattern within about 10–15% luminance of the base colour, so text and bubbles stay readable in both themes. In dark mode, dim light wallpapers (WhatsApp uses a dimming slider, default around 30–50%).
- **User uploads:** downscale on import so the longest side is 2400–3200 px, re-encode to WebP q85, and strip EXIF (privacy, rotation). Then store a single copy in app-private storage.
