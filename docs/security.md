# Security scanning: CodeQL, Dependabot and secret scanning

## What it is

Three GitHub features, all free for public repositories:

- **CodeQL** analyses the code for security bugs, such as injection or unsafe deserialisation, and reports them as code scanning alerts.
- **Dependabot** raises alerts for dependencies with known vulnerabilities, and opens PRs to keep dependencies up to date.
- **Secret scanning** looks for committed credentials, and **push protection** blocks a push that contains one.

## Why it was chosen

- **Built into GitHub** and needs almost no maintenance: no accounts, tokens or servers.
- Covers the three common ways a service goes wrong: a bug in our code, a vulnerable dependency, and a leaked secret.

## How it's wired in

| Feature | Where | What |
|---|---|---|
| CodeQL | Repository settings, code scanning default setup | Scans Java and the GitHub Actions workflows on every PR, every push to `main`, and weekly. No workflow file: GitHub manages it. |
| Dependabot alerts | Repository settings | Alerts on vulnerable dependencies from the dependency graph. |
| Dependabot version updates | [`.github/dependabot.yml`](../.github/dependabot.yml) | A weekly PR for Gradle (the version catalog, `buildSrc`, plugins and the wrapper) and one for GitHub Actions. Minor and patch updates are grouped into one PR per ecosystem. Majors get their own. |
| Secret scanning and push protection | Repository settings | Blocks pushes containing known credential formats, and alerts on any already committed. |

Conventions:
- **Dependabot PRs go through CI like any other PR.** Merge them once green. Read the release notes for majors.
- **Spring-managed libraries aren't updated one by one.** Their versions come from the Spring Boot BOM, so they move when Spring Boot does.
- **Don't dismiss a CodeQL alert without a reason** in the dismissal comment.

## Useful commands and links

```sh
gh api repos/nmccarra/copperfjord/code-scanning/alerts --jq '.[] | [.rule.id, .state] | @tsv'
gh api repos/nmccarra/copperfjord/dependabot/alerts --jq '.[] | [.dependency.package.name, .state] | @tsv'
gh pr list --author 'app/dependabot'
```

- The repository's **Security** tab lists all alerts.
- [CodeQL default setup](https://docs.github.com/code-security/code-scanning/enabling-code-scanning/configuring-default-setup-for-code-scanning)
- [Dependabot version updates](https://docs.github.com/code-security/dependabot/dependabot-version-updates/configuring-dependabot-version-updates)
- [Secret scanning push protection](https://docs.github.com/code-security/secret-scanning/introduction/about-push-protection)
