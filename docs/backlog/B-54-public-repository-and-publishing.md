---
id: B-54
title: "A public repository, publishing on every main, the site on Pages"
status: open
priority: P2
size: M
stage: stage-4-product
blocked_by: [B-01, B-49]
---

# B-54 — A public repository, publishing on every main, the site on Pages

The repository is local. The line publishes `<version>.<run>` to Reposilite on every push to `main` through sborka's `publish-wip.yaml` and the sample to GitHub Pages.

- **The decision and its reason.** In the order of `cmp-ui-library` §11: read the history for private names and paths, publish to Maven Local and check the six coordinates, push without the publish workflow, then add it by pull request.
- Rejected: going public before the licence ([B-49](B-49-licence.md)).

- AC: both gates green in CI on the first `main`; a snapshot resolves from a separate project.
- Anchors: `.github/workflows/check.yaml`
