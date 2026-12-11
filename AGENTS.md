# Console Log Text Replacer

This Jenkins plugin applies configurable text replacements to build console output. It is packaged as a Maven HPI. The POM targets Java 11 bytecode and Jenkins 2.426.3.

## Implementation and testing scope

- Implement, prototype, and test features using changes confined to this plugin repository and the APIs available in unmodified, released Jenkins core and dependency plugins.
- Do not patch Jenkins core, other plugins, or shared infrastructure to make this plugin work or to prove that a proposed feature works. This applies to temporary checkouts, local dependency builds, and test-only patches.
- Inspect external source code and use unmodified dependencies, test fixtures defined in this repository, and isolated Jenkins instances as needed. If the released APIs cannot support the requested behavior, report the limitation and propose an approach that stays within this plugin.

## Build and verification

- Run `mvn test` from the repository root to run the console filter tests and the Jenkins Test Harness Freestyle test. Use Maven 3.9.9 and JDK 11 to reproduce the baseline build.
- Run `mvn package` to build the HPI in `target/`.
- Before release, install the same HPI on Jenkins 2.426.3 with Java 11 and on current LTS with its supported Java runtime.
- To verify behavior in Jenkins, enable **Console Log Text Replacer** on a Freestyle job, set **Configuration File** to a JSON file readable by the Jenkins controller, and run a build that emits matching and nonmatching lines.

## Changelog

- Every change included in a published release must be recorded in `CHANGELOG.md` before publication. Update it with the code change and check it against the release diff before triggering CD.

## Code map

- `src/main/java/com/tzach/plugin/consolelogtextreplacer/` contains the plugin implementation.
- `ConsoleLogFormatterSimpleBuildWrapper` binds the per-job `configfile` setting, validates it in the Jenkins form, and creates the console log filter.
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
- Preserve the persisted Jenkins field name `configfile` and the JSON keys `entries`, `text`, and `replaceto` when maintaining compatibility with existing jobs.
- Freestyle jobs can store rules in the `inlineRules` field. Nonblank inline JSON takes precedence over the file path. Both sources use the same JSON format.
- Blank rule sources or an empty rules array pass output through. Invalid selected rules or an unreadable selected file fail the build during logger setup and write a diagnostic to the build log.
- The line transformation uses the JVM default charset in both directions. Check encoding when modifying logger behavior.
