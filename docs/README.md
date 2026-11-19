# docs — field-ui

field-ui is a Compose Multiplatform UI kit in which every control is a shape on one continuous
field, moved by a medium and lit by its neighbours. The documentation is layered, and links run top
to bottom.

```
[ Research (why the architecture is what it is) ]
        ↓
[ Services (how each module is built) ]
```

| Layer | Directory | Answers | Source of truth |
|---|---|---|---|
| Research | `research/` | *why* it is built this way; what is verified, what is a hypothesis | the artefacts each fact names, first of all `reference/design-system/` |
| Services | `services/` | *how* a module is built, configured and verified | the module's build file and code |

There is no `features/`, `screens/` or `api/` layer. A component library has no end-user feature
flow or HTTP contract, and its "screens" are the design's artboards, vendored in
`reference/design-system/canvas/` and measured against rather than re-described here.

**Backlog** — [backlog.md](../backlog.md): the order of work and the stages. The items themselves
are one file each in [`backlog/`](backlog/), cited as `[B-15](backlog/B-15-button.md)`.

## Conventions

- **`id`** in the frontmatter is unique and equals the filename.
- Cross-layer links are ids in the frontmatter and ordinary markdown links in the body.
- **The primary consumer is a coding agent.** Every document carries code anchors, paths to the
  file or directory, so the reader reaches the code in one hop. A value that lives in the design or
  in code is cited by path, not copied.
- A file in another repository is cited as an address at a commit, `owner/repo@<sha>!/<path>`; a
  class inside a published artefact as `group:artifact:version!/<path>`.
- Language: **English** (research D11). The vendored design is in Russian and stays so. Code
  identifiers and the design's strings verbatim.

## Templates

`templates/` holds a copy of the document templates, so the format travels with the repository.

## Checks

The Makefile runs docs-bootstrap's checks at the version `.github/workflows/check.yaml` pins, and CI
runs the same targets:

```bash
pip install pyyaml
make check      # the gate, then the reports: what CI runs
make fix        # regenerate the backlog index, append missing coverage-map lines
```

## Coverage map

The list below is **checked** against the files on disk: a document missing here, or an entry with
no file behind it, fails the coverage check.

### Research (1)

- [x] [research-architecture](research/research-architecture.md) — what was imported and verified, the decisions, the open hypotheses

### Services (1)

- [x] [field-core](services/field-core.md) — the library module: targets, gates, quirks
