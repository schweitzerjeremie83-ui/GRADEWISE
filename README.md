# GRADEWISE — Android V1

GRADEWISE is a Pokémon-card pre-grading and grading-arbitrage assistant.

## Current scaffold
- Native Android app: Kotlin + Jetpack Compose
- Initial navigation shell: Scanner, Collection, Market, Settings
- Domain models for inspections and grade distributions
- Expected-value profit calculator
- Dependencies prepared for Room, CameraX, Retrofit and image loading

## Architecture
- `ui`: Compose screens and navigation
- `data`: Room entities/DAOs, repositories, image metadata
- `domain`: grading criteria, scoring, probability and profit use cases
- `vision`: card boundary detection, perspective correction, centering and defect candidates
- `ai`: multimodal inspection API client and response validation
- `camera`: guided capture flow (front/back/corners/surface under angled light)

## Important grading principles
1. Do not claim that a photo-based system can guarantee a PSA grade.
2. Keep geometric measurements separate from visual-model judgements.
3. Return per-criterion evidence, image regions and confidence/visibility warnings.
4. Grade probabilities must be calibrated against a representative dataset of cards with known PSA outcomes.
5. The PSA 10/9/8 distribution is an estimate, not a PSA-issued subgrade.

## Build
Open this folder in Android Studio (JDK 17; Android SDK 35), allow Gradle sync, then run the `app` configuration on a device or emulator.

## Next milestones
- M1: guided multi-photo import/capture and local inspection history
- M2: OpenCV card detection, perspective correction and centering measurements
- M3: AI-assisted surface/corner/edge observations with strict JSON schema
- M4: calibrated grade probability model and confidence thresholds
- M5: market price inputs, fee profiles and buy/no-buy recommendation

No API key or remote service is configured in this scaffold.
