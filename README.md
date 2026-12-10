# Console Log Text Replacer

The plugin allows replacing text written to the console.
Can be used to hide text / re-format / support multi-languages

Leave **Configuration File** blank to pass console output through. If a configured file cannot be opened, parsed, or validated, the plugin fails the build before its steps run and reports the reason in the console.

To mask text in all Pipeline console logs, open **Manage Jenkins → Security → Console Log Text Replacer** and enter one literal word or phrase per line in **Text to mask in Pipeline logs**. Matches are case-sensitive and are replaced with `****`. Leave the list blank to disable this filter. The list applies to new console output and works with existing Pipelines.

## Compatibility and installation

The minimum Jenkins version is 2.426.3. The plugin targets Java 11 bytecode.

To install from source, run `mvn package` with Maven 3.9.9 and JDK 11. In Jenkins, open **Manage Jenkins → Plugins → Advanced settings**, upload `target/console-log-text-replacer.hpi`, and restart Jenkins if prompted. Manual installation is also available on older controllers that receive fallback Update Center metadata.

See the [changelog](CHANGELOG.md) for release changes.
