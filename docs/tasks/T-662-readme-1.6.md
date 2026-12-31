# T-662 README for version 1.6

- Goal: the README describes version 1.6 and shows the current screenshots.
- Affected files: `README.md`, `docs/screenshots/`, `CHANGELOG.md`.
- Acceptance: new features are listed; the pictures are the ones of the website (`gh-pages`, `img/shots`) as JPEG; every picture linked in the README exists.
- Risks: none for the app. Three outdated pictures without a new counterpart were removed (search, automatic genres, person page).
- Documentation: this is the change. No website page is affected.
- Test results: picture links checked by script. No app code changed.
- Added on request (same pull request): CI builds only what is needed (`.github/workflows/build.yml`, related docs). Not run on `dev` yet.
- Status: done, waiting for review.
