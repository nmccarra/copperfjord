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
6. **`docker compose --profile app up --build --wait app`** builds the API image from the Dockerfile and starts it with Postgres. It starts only the `app` service, not the map frontend, which [copperfjord-spa](https://github.com/nmccarra/copperfjord-spa)'s own CI builds, so a change there can't fail this build.
7. **A health check** polls `/actuator/health` until the API answers, and prints the app's logs if it never does. The image isn't pushed anywhere.
8. **`actions/upload-artifact`** keeps every module's test reports for 7 days when the build fails.

Conventions:
- **Code checks run in `./gradlew build`**, not as workflow steps, so a local build catches the same failures. Only the Docker smoke test is a workflow step, since it needs the built image.
- **The token can only read the code**, and write PR comments for the coverage report (`contents: read`, `pull-requests: write`).
- **A new push to a PR cancels its older run.** Runs on `main` always finish.
- **A 15-minute timeout** stops a stuck run, for example a container that never starts.

### Releases

A second workflow, [`.github/workflows/release.yml`](../.github/workflows/release.yml), runs when a GitHub release is published. It starts the application on the release tag, saves the OpenAPI spec it serves, and attaches it to the release as `openapi.json`. The frontend can then generate its types from a fixed version of the API. It's the only workflow that can write to the repository (`contents: write`), so that it can upload the file.

To publish a release: `gh release create v0.1.0 --generate-notes`.

### Branch protection

A repository ruleset, **Protect main** (Settings → Rules → Rulesets), applies to `main`, with no bypass for anyone:

- **Changes go through a PR.** No approval is required, because GitHub doesn't let you approve your own PR.
- **The "Build and test" check must pass.** The branch doesn't have to be up to date with `main` first, so stacked PRs don't need an extra update after each merge.
- **CodeQL must not find** a high or critical security alert, or any error-level alert.
- **Squash merge only**, so each PR lands as one commit on `main`.
- **No force pushes, and `main` can't be deleted.**

Merged branches are deleted automatically (a repository setting).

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
