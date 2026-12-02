# Free Asset and Licence Register

Status: Research shortlist (2026-12-03)

## Policy

Prefer original procedural rendering for the stained-glass board, bottles, moulds, glass highlights and shatter effects. These visuals define the game's identity and should not be replaced with mismatched generic packs.

For any third-party asset that ships in the app:
1. verify the licence on the original creator/source page at the time of download;
2. retain the original licence/attribution file in the repository;
3. record asset name, author, source URL, exact licence and any modifications;
4. do not assume that a site's general licence applies to every item unless the source explicitly says so.

The first release should prefer CC0 assets to reduce attribution and redistribution complexity.

## Shortlist

| Source / asset | Intended use | Licence evidence | Decision |
|---|---|---|---|
| Kenney — Interface Sounds | UI taps, toggles and menu feedback | CC0 stated on asset page | Approved candidate |
| Kenney — Impact Sounds | General impacts and foley layers | CC0 stated on asset page | Approved candidate |
| OpenGameArt — Glass Break by Till Behrend | Glass-break base sound, layered with procedural high-frequency tinkles | CC0 stated on asset page; author permission note is included on page | Approved candidate; preserve source file metadata |
| Poly Haven | Optional high-quality material references or textures if a later 3D/rendered scene needs them | All assets CC0 according to its licence page | Approved source; likely unnecessary for native 2D UI |
| ambientCG | Optional CC0 PBR texture references | Site states all assets CC0 | Approved source; likely unnecessary for native 2D UI |

## Source links

- Kenney licence/support: https://kenney.nl/support
- Kenney Interface Sounds: https://kenney.nl/assets/interface-sounds
- Kenney Impact Sounds: https://kenney.nl/assets/impact-sounds
- OpenGameArt Glass Break: https://opengameart.org/content/glass-break
- Poly Haven licence: https://polyhaven.com/license
- ambientCG: https://ambientcg.com/

## Not approved without per-item review

- OpenGameArt items with GPL, CC BY-SA, custom or unclear licences.
- Freesound items unless the individual sound is explicitly CC0 or has a licence compatible with commercial redistribution.
- Any asset requiring payment, credits, a subscription, an API key or an online download at runtime.
- AI-generated assets whose source/reference rights are unclear.

## First-pass asset strategy

The game should remain fully playable offline and contain no external runtime asset dependency. Generate glass geometry, colour patterns, highlights, liquid movement, board cells and shatter particles procedurally. Import only a small, curated set of sound effects after checking and recording each original licence.
