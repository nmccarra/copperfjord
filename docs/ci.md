# CI: GitHub Actions

## What it is

**GitHub Actions** runs workflows on GitHub's machines in response to repository events. The CI workflow builds and tests every change.

## Why it was chosen

- **Every change is built and tested before it reaches `main`.**
- It's built into GitHub, where the code, issues and PRs already are, and it's free for public repositories.
- The official `setup-java` and `setup-gradle` actions install the JDK and cache Gradle with a few lines of config.

## How it's wired in

One workflow, [`.github/workflows/ci.yml`](../.github/workflows/ci.yml), runs on every pull request and every push to `main`:

1. **`actions/checkout`** checks out the code.
2. **`actions/setup-java`** installs Corretto 25, the same JDK as the Gradle toolchain.
3. **`gradle/actions/setup-gradle`** caches dependencies and build outputs between runs, and validates the Gradle wrapper's checksum, so a tampered wrapper jar fails the run.
4. **`./gradlew build`** runs the same command as locally: format check, Error Prone, every module's tests and the coverage minimum. The Testcontainers tests use the runner's Docker.
5. **`madrapps/jacoco-report`**, on PRs only, posts coverage for the project and the changed files as a comment, and updates the same comment on later pushes. It shows JaCoCo's instruction coverage, because the released action can't report lines, so its numbers differ slightly from the line minimum. It only reports. Gradle enforces the minimum.
6. **`actions/upload-artifact`** keeps every module's test reports for 7 days when the build fails.

Conventions:
- **CI runs exactly `./gradlew build`.** Checks are added to the Gradle build, not as workflow steps, so a local build catches the same failures.
- **The token can only read the code**, and write PR comments for the coverage report (`contents: read`, `pull-requests: write`).
- **A new push to a PR cancels its older run.** Runs on `main` always finish.
- **A 15-minute timeout** stops a stuck run, for example a container that never starts.

## Useful commands and links

```sh
gh run list                 # recent runs
gh run watch                # follow the current run
gh run view --log-failed    # logs of the failed steps
gh pr checks                # checks on the current branch's PR
```

- [GitHub Actions documentation](https://docs.github.com/actions)
- [`actions/setup-java`](https://github.com/actions/setup-java)
- [`gradle/actions/setup-gradle`](https://github.com/gradle/actions/blob/main/docs/setup-gradle.md)
