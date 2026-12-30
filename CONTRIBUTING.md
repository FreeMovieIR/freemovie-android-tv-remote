# Contributing to FreeMovie Remote

Thank you for helping improve FreeMovie Remote!

## Development Setup

1. Install JDK 17 and Android SDK (compileSdk 36).
2. Build and run unit tests:

```bash
./gradlew assembleDebug testDebugUnitTest --no-daemon
```

## Pull Request Guidelines

- Keep UI changes accessible and RTL-friendly (Persian).
- Add unit tests under `app/src/test/` for new parsers, formatters, or state logic.
- Never commit keystores, tokens, or `local.properties`.
