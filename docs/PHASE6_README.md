# TAXELEA v0.6 — SSC CGL Mock Analytics

Cumulative source for phases 1–6. Preserves the 8:00 AM SSC CGL ASO–MEA timetable and 12-hour display. Adds mock score recording, Tier I/Tier II presets, custom sectional tests, error journal, subject accuracy and mock contributions.

## Run

Requirements: Java 21, Maven 3.9+, Docker, Android Studio for native Android workspace.

```bash
docker compose up -d
export TAXELEA_JWT_SECRET=$(openssl rand -base64 32)
cd backend
mvn spring-boot:run
```

Flyway applies V1–V5 automatically. Back up existing data before upgrading. Register a user and pass the Bearer access token to all academic endpoints.

## Documentation

- [Authentication and focus API](docs/API.md)
- [Academic API](docs/ACADEMIC_API.md)
- [8 AM SSC CGL preset](docs/SSC_CGL_PRESET.md)
- [Contribution API](docs/CONTRIBUTION_API.md)
- [Mock analytics API](docs/MOCK_API.md)
- [Roadmap](docs/ROADMAP.md)
- [Managed-device guidance](docs/MANAGED_DEVICE.md)

## Verification

```bash
./scripts/test-core.sh
./scripts/test-academic.sh
./scripts/test-ssc-preset.sh
./scripts/test-contributions.sh
./scripts/test-mocks.sh
cd backend && mvn test
```

Standalone checks: 20 Kotlin focus, 26 academic, 122 timetable, 44 contribution, 34 mock = 246 passed. Twelve Spring Boot integration test methods are authored, not executed. No Maven, Docker/PostgreSQL, Android SDK or Flutter tooling is available in the environment. The complete backend and Android sources have not been compiled. No APK is included. Flutter integration, device testing and automatic focus uploads are pending. Third-party scores require manual entry; there is no Testbook API integration. DEST scoring/qualification and official percentile/normalization are not implemented. Qualifying computer marks are kept separate from Tier II main marks.
