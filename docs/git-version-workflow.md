# Git Version Workflow

## Branches

- `main`: stable snapshots that can be installed on the phone.
- `develop`: daily development branch.

Recommended workflow:

```powershell
git switch develop
git status
git add <files>
git commit -m "Describe the change"
```

When a development version is stable:

```powershell
git switch main
git merge develop
git tag v1.2-feature-name
```

## Useful Commands

Check current changes:

```powershell
git status
```

View recent versions:

```powershell
git log --oneline --decorate -10
git tag
```

Return to a saved version temporarily:

```powershell
git switch --detach v1.1-careloop-time-agent
```

Return to normal development:

```powershell
git switch develop
```

Create a new feature branch:

```powershell
git switch -c feature/time-agent-archives
```

Discard only one file's uncommitted local edits:

```powershell
git restore path/to/file
```

Do not use broad destructive commands such as `git reset --hard` unless you are
certain you want to remove all uncommitted work.

## Local Notes

- Build outputs, temporary files, Android Studio metadata, local SDK paths,
  APKs, and device backup files are ignored by `.gitignore`.
- The repository has `.gitattributes` so text/binary files are handled more
  predictably on Windows.

