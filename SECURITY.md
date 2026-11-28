# Security Policy

## Reporting a vulnerability
Please report privately through GitHub's "Report a vulnerability" (Security tab -> Advisories) instead of a public issue.
Include steps to reproduce and the affected version. We aim to acknowledge within 7 days.

## Scope and design notes
- User data (preferences, history, searches, downloads metadata) is stored **locally only**. Nothing is sent to a server by the app itself.
- No secret keys, passwords or tokens belong in the repository or the APK. Use a backend you control for provider credentials.
- Downloads are written to app-specific storage and fetch only URLs returned by the media source.
- Do not log tokens or full authorized URLs.
