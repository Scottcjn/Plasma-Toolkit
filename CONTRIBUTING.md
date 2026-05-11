# Contributing to Plasma Toolkit

Thanks for helping improve Plasma Toolkit. This repository is a Scala/sbt
library for working with Ergo AVL tree based Plasma maps, so contributions
should keep the library behavior predictable and the examples easy to follow.

## Setup

1. Fork the repository and clone your fork.
2. Create a branch for your change:

   ```bash
   git checkout -b docs/update-plasma-toolkit
   ```

3. Install a JDK and sbt compatible with the Scala version in `build.sbt`.
4. Make focused edits in `src/main`, `src/test`, `README.MD`, or `documents/`.

## What to Contribute

Good contributions include:

- Documentation updates for Plasma maps, local storage, proxy maps, and proofs.
- Scala examples that clarify Ergo Appkit integration.
- Tests for collection behavior, serialization, manifests, and LevelDB-backed
  storage.
- Small fixes that keep API behavior and examples aligned.

Avoid adding:

- Unrelated blockchain or wallet features.
- Generated build artifacts, local database files, or IDE-specific files.
- Large rewrites mixed with documentation-only edits.
- Links that do not resolve or only point to placeholder pages.

## Code Style

- Keep Scala code clear and explicit.
- Preserve existing package organization under `work.lithos.plasma`.
- Add or update tests when changing collection behavior or serialization.
- Keep README examples short enough to copy and adapt.

## Validation

For documentation-only changes, run:

```bash
git diff --check
```

For code or test changes, also run the relevant sbt checks, for example:

```bash
sbt test
```

If local dependency resolution prevents a full test run, explain that in the
pull request and describe any narrower validation you performed.

## Pull Request Guidelines

When opening a pull request:

- Explain what changed and why.
- List any files or examples you updated.
- Include validation commands and results.
- Keep unrelated formatting changes out of the same PR.

Small, focused pull requests are easier to review and merge.
