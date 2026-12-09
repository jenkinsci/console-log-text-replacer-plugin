# Console Log Text Replacer

This Jenkins plugin applies configurable text replacements to build console output. It is packaged as a Maven HPI. The POM targets Java 11 bytecode and Jenkins 2.426.3.

## Build and verification

- Run `mvn test` from the repository root to run the console filter tests and the Jenkins Test Harness Freestyle test. Use Maven 3.9.9 and JDK 11 to reproduce the baseline build.
- Run `mvn package` to build the HPI in `target/`.
- Before release, install the same HPI on Jenkins 2.426.3 with Java 11 and on current LTS with its supported Java runtime.
- To verify behavior in Jenkins, enable **Console Log Text Replacer** on a Freestyle job, set **Configuration File** to a JSON file readable by the Jenkins controller, and run a build that emits matching and nonmatching lines.

## Code map

- `src/main/java/com/tzach/plugin/consolelogtextreplacer/` contains the plugin implementation.
- `ConsoleLogFormatterSimpleBuildWrapper` binds the per-job `configfile` setting, validates it in the Jenkins form, and creates the console log filter.
- `ConsoleLogFilterImpl` loads the JSON with Gson and wraps the logger output stream in `MyLine`.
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
- Form validation and runtime loading are separate code paths. When changing the config format or handling of invalid input, check both paths and keep the help example in sync.
- The current filter drops output when the parsed configuration is null, including after an I/O failure opening the file. The line transformation currently uses the JVM default charset in both directions. Check these cases when modifying logger behavior.
