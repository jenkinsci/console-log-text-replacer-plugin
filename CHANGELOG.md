# Changelog

## Unreleased

- Freestyle jobs can now paste JSON rules directly into **Inline JSON Rules**. Existing **Configuration File** paths still work when the inline field is blank.
- Enabled automatic releases after a successful Jenkins build on `master` when the release draft contains qualifying changes. Manual validation remains available.

## 16.v54ef6329b_488

- Added a controller-wide list of literal words and phrases to mask in Pipeline console output. Configure it under **Manage Jenkins → Security → Console Log Text Replacer**. Matches are case-sensitive and replaced with `****`. Existing Pipelines use the list without Jenkinsfile changes.

## 13.v0992c6d857d5

- Added per-job literal replacements for Freestyle console output. Rules are applied in JSON array order, and an empty replacement removes the matched text.
- A blank Freestyle configuration passes output through. An unreadable or invalid rules file fails the build during logger setup and reports the reason in the console.
- Requires Jenkins 2.426.3 or newer and targets Java 11 bytecode.
