# Console Log Text Replacer

This Jenkins plugin applies configurable text replacements to build console output. It is packaged as a Maven HPI. The POM targets Java 11 bytecode and Jenkins 2.426.3.

## Implementation and testing scope

- Implement, prototype, and test features using changes confined to this plugin repository and the APIs available in unmodified, released Jenkins core and dependency plugins.
- Do not patch Jenkins core, other plugins, or shared infrastructure to make this plugin work or to prove that a proposed feature works. This applies to temporary checkouts, local dependency builds, and test-only patches.
- Inspect external source code and use unmodified dependencies, test fixtures defined in this repository, and isolated Jenkins instances as needed. If the released APIs cannot support the requested behavior, report the limitation and propose an approach that stays within this plugin.

## Build and verification

- Consult the user and get their approval before changing or removing any existing test. Add new tests independently when expanding coverage.

- Run `mvn test` from the repository root to run the console filter tests and the Jenkins Test Harness Freestyle test. Use Maven 3.9.9 and JDK 11 to reproduce the baseline build.
- Run `mvn package` to build the HPI in `target/`.
- Before release, install the same HPI on Jenkins 2.426.3 with Java 11 and on current LTS with its supported Java runtime.
- To verify behavior in Jenkins, enable **Console Log Text Replacer** on a Freestyle job, paste JSON into **Inline JSON Rules**, and run a build that emits matching and nonmatching lines.

## Changelog

- Every change included in a published release must be recorded in `CHANGELOG.md` before publication. Update it with the code change and check it against the release diff before triggering CD.

## Code map

- `src/main/java/com/tzach/plugin/consolelogtextreplacer/` contains the plugin implementation.
- `ConsoleLogFormatterSimpleBuildWrapper` binds and validates the per-job `inlineRules` setting and creates the console log filter.
- `ConfigurationFile` loads and validates the JSON for the form and the console filter. `ConsoleLogFilterImpl` wraps the logger output stream in `MyLine` when valid rules are present.
- `ConfigurationFile` and `ConfigurationFileEntry` define the JSON structure. `MyLine` applies the rules and writes the resulting bytes to the logger.
- The matching package under `src/main/resources/` contains the Jelly configuration form and its help text, under `ConsoleLogFormatterSimpleBuildWrapper/`.

## Configuration and behavior

```json
{
  "entries": [
    { "text": "hello", "replaceto": "shalom" }
  ]
}
```

- Each rule replaces literal text within one line. Rules run in JSON array order, so a later rule can match the output of an earlier rule. An empty `replaceto` removes the matched text.
- Preserve the JSON keys `entries`, `text`, and `replaceto`. Retain the persisted `configfile` value only to detect jobs that still need migration, including after resaving those jobs.
- Freestyle jobs use inline JSON rules. Blank inline rules pass output through for jobs without a legacy path. Jobs with a legacy path and blank inline rules, or with invalid inline rules, fail during logger setup and write a diagnostic to the build log.
- Pipeline inline rules are a per-job property. Preserve scoped credential masking before applying replacements and apply global Pipeline masking to the replacement output.
- Freestyle replacements use the JVM default charset. Pipeline filters use the build charset. Check encoding when modifying logger behavior.
