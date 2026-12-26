# Releasing a version

For maintainers. Published versions cannot be changed or removed from Maven Central.

One-time setup, in `~/.gradle/gradle.properties` (never in the repository): `mavenCentralUsername` and
`mavenCentralPassword` of a [Central Portal token](https://central.sonatype.com/usertoken), `signing.keyId`,
`signing.password` and `signing.secretKeyRingFile` of a GPG key published to a key server.

1. Set the version in `gradle/libs.versions.toml` (`kifcmp`) and `README.md`, describe it in `CHANGELOG.md`.
2. Run the tests of the framework, see the README.
3. Upload (needs a Mac, because of the iOS targets):

   ```bash
   ./gradlew -p kotlin publishToMavenCentral
   ./gradlew -p gradle-plugin publishToMavenCentral
   ```

4. Check both deployments on <https://central.sonatype.com/publishing/deployments> and press **Publish**.
   **Drop** cancels an upload that is not published yet.
5. Push the commit and a tag with the same version: Swift Package Manager takes the version from the tag.
