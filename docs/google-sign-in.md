# Google sign-in

Optional. Password sign-in keeps working, and the Google button appears only when a client ID is configured.

## Set up (about five minutes)

1. Open [Google Cloud Console → APIs & Services → Credentials](https://console.cloud.google.com/apis/credentials) and pick or create a project.
2. If asked, configure the consent screen: **External**, an app name and your contact email. While it is in *Testing*, add your Google address as a test user.
3. **Create credentials → OAuth client ID → Web application**.
4. Under **Authorised JavaScript origins** add both `http://localhost` and `http://localhost:5173` (and your deployed web address later). No redirect URI is needed.
5. Copy the client ID into `.env`. No client secret is used.

```
GOOGLE_CLIENT_ID=1234567890-abc.apps.googleusercontent.com
SENTINELX_GOOGLE_ADMIN_EMAIL=you@gmail.com
```

6. Restart: `.\scripts\stop-all.ps1` then `.\scripts\start-all.ps1`.

## Who can sign in

A Google account grants nothing on its own. An administrator links an address to a user (**Users → Link email**), and that user's role applies. `SENTINELX_GOOGLE_ADMIN_EMAIL` links the first one to `admin`.

- Only Gmail and Google Workspace addresses are accepted.
- The first successful sign-in binds the user to that Google account ID; changing the email resets the binding.
- Disabled users are refused.

## How it is verified

The browser receives an ID token from Google and posts it to `POST /api/auth/google`. The API checks the signature against Google's public keys, then issuer, audience (your client ID), expiry and verified email, and issues the normal SentinelX token. The API needs outbound HTTPS to `www.googleapis.com`.

Claim checks are unit tested with a local key. A real Google login is not automated.
