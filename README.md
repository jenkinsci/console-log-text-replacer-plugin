# Console Log Text Replacer

Console Log Text Replacer changes text as Jenkins writes it to the build console. Use it to hide known values in Pipeline logs or to replace and remove text in individual Pipeline and Freestyle jobs.

## Mask text in Pipeline logs

1. Open **Manage Jenkins → Security** and find **Console Log Text Replacer**.
2. In **Text to mask in Pipeline logs**, enter one word or phrase per line, then save.

   ```text
   example-token
   internal.example.test
   ```

Jenkins displays `Connecting to internal.example.test` as `Connecting to ****`. The list applies to new console output from existing Pipelines without any Jenkinsfile changes. Matches are literal and case-sensitive. Clear the list to turn off this filter.

## Replace text in a Pipeline job

Open the Pipeline job’s **Configure** page and find **Inline JSON Rules** under **General**. Paste the same JSON shown below and save. The rules apply to that job, and the global Pipeline masking list remains active. Existing Jenkinsfiles work with these settings as written.

## Replace text in a Freestyle job

1. Open the Freestyle job’s **Configure** page. Under **Build Environment**, enable **Console Log Text Replacer**.
2. Paste rules like the example below into **Inline JSON Rules**.
3. Save and run the job to see the replacements in **Console Output**.

```json
{
  "entries": [
    { "text": "hello", "replaceto": "shalom" },
    { "text": "[DEBUG] ", "replaceto": "" }
  ]
}
```

With these rules, `[DEBUG] hello` becomes `shalom`. The plugin applies literal, case-sensitive replacements to each line in the order listed. An empty replacement removes the matched text.

Inline rules are stored in the job configuration. Use example values when testing and keep live credentials out of inline rules.

### Migrate a job that used a rules file

Copy the JSON from the old file into **Inline JSON Rules** and save the job. The JSON format is the same. Until you migrate, a job configured only with a file path fails before running build steps and prints a migration message.

For jobs with no previous file configuration, leave **Inline JSON Rules** blank to pass console output through. Invalid inline rules fail the build before its steps run and the console shows the reason.

## Compatibility and installation

The minimum Jenkins version is 2.426.3. The plugin targets Java 11 bytecode.

To install from source, run `mvn package` with Maven 3.9.9 and JDK 11. In Jenkins, open **Manage Jenkins → Plugins → Advanced settings**, upload `target/console-log-text-replacer.hpi`, and restart Jenkins if prompted. Manual installation is also available on older controllers that receive fallback Update Center metadata.

See the [changelog](CHANGELOG.md) for release changes.
