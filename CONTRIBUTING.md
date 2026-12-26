# Contributing

Thank you for your interest in improving SupTo Gallery.

This is a focused personal Android gallery project. Small, well-scoped improvements are easiest to review and maintain.

## Before opening a change

1. Check existing issues and discussions for related work.
2. For a larger change, open an issue first to describe the motivation and proposed approach.
3. Keep pull requests focused; avoid unrelated formatting or dependency changes.

## Development checks

Before submitting a pull request, run:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```

When relevant, also build the Release variant:

```bash
gradle --no-daemon assembleRelease
```

## Pull request expectations

- Explain what changed and why.
- Include reproduction steps for bug fixes.
- Update documentation when behavior or setup changes.
- Do not commit generated build output, local configuration, keystores, or secrets.
- Preserve Android media permission behavior across supported API levels.
- Keep the app local-first; do not add analytics, tracking, or network access without a clear need and explicit discussion.

By submitting a contribution, you agree that your contribution may be reviewed and integrated into this repository. No additional license terms are implied by this guide.
