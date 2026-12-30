# Contributing to HypixlNew-REcreate

Open issues and pull requests against `hayleyqwee/HypixlNew-REcreate`, branch `main`. This fork is independent of [Swofty-Developments/HypixelRecreation](https://github.com/Swofty-Developments/HypixelRecreation).

1. Find the task on the [feature board](https://github.com/users/hayleyqwee/projects/2/views/1) and check its acceptance criteria in [SKYBLOCK_PROGRESS.md](SKYBLOCK_PROGRESS.md).
2. Use Java 25 and the Gradle wrapper. Start with a focused test, for example `./gradlew :type.skyblockgeneric:profileCreationTest`. On Windows use `.\gradlew.bat`.
3. Run `./gradlew :type.skyblockgeneric:test` once at the end of the feature. Report skipped tests and any manual checks still needed.
4. Include the task ID, reproduction steps, expected behavior and actual results in the pull request. Update only the checklist entries covered by your changes.

Keep credentials, local configuration, player data and database backups out of commits and issue reports.
