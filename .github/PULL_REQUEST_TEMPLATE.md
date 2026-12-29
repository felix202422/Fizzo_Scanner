## Summary

<!-- Describe what this PR changes and why. -->

## Related Issue

<!-- Link related issue(s), e.g., Fixes #12 -->

## Type of Change

- [ ] Bug fix (`fix`)
- [ ] New feature (`feature`)
- [ ] UI / UX improvement
- [ ] Localization / translation update (`i18n`)
- [ ] Refactoring / performance improvement
- [ ] Documentation (`docs`)
- [ ] CI / build configuration

## Screenshots or Demo

<!-- Add before/after screenshots or screen recordings for any UI changes. -->

## Checklist

- [ ] Changes compile cleanly with `./gradlew :app:assembleDebug`
- [ ] Unit tests pass with `./gradlew :app:testDebugUnitTest`
- [ ] New UI uses Material 3 theme tokens (`MaterialTheme.colorScheme` / `LocalExtraFizzoColors`)
- [ ] Interactive controls preserve `>= 48.dp` touch targets, `contentDescription`, and `Modifier.testTag(...)`
- [ ] User-facing text is placed in `AppStrings.kt`
- [ ] No broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*`) added
- [ ] No API keys, keystores, `.env`, or credentials committed
- [ ] `CHANGELOG.md` updated under `[Unreleased]` (if user-visible)
