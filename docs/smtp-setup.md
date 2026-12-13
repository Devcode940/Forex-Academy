# Enabling email (SMTP)

**Current state: no SMTP provider is configured on the Supabase project
`mcgrjuwkwzyymqkeoiky`.** Every `smtp_*` setting is `null`.

## What that means today

| Flow | Works? | Why |
| --- | --- | --- |
| Sign up + sign in | ✅ yes | `mailer_autoconfirm = true` skips the confirmation email |
| Password reset | ❌ no | needs to send an email |
| Inviting a user from `/users` | ⚠️ partial | the `auth.users` row is created, but the invite email never arrives |
| Email change | ❌ no | needs a confirmation link |

`mailer_autoconfirm = true` is a deliberate compensating control: without it nobody
could sign up at all.

## Why this cannot be automated from the repo

Two independent blockers, both verified:

1. **The database cannot hold these settings.** GoTrue stores SMTP in the project's
   control-plane configuration, not in a table. `auth` has 27 tables and none is
   `config` (`select table_name from information_schema.tables where table_schema='auth'`).
2. **`ALTER SYSTEM` is not permitted.** The connector's database role is `postgres`
   but `rolsuper = false`:
   ```sql
   select rolsuper, rolname from pg_roles where rolname = current_user;
   -- false | postgres
   ```
3. The Supabase connector's `update_auth_config` tool exposes only:
   `site_url`, `uri_allow_list`, `jwt_exp`, `disable_signup`,
   `external_email_enabled`, `external_phone_enabled`, `mailer_autoconfirm`,
   `sms_autoconfirm`, `security_refresh_token_rotation_enabled`,
   `security_refresh_token_reuse_interval`.
   There is **no** `smtp_host`, `smtp_port`, `smtp_user`, `smtp_pass`,
   `smtp_admin_email` or `smtp_sender_name` field.

So this is the one task in the checklist that needs a human in the Supabase dashboard.

## Runbook

You need an SMTP provider. **Resend** is the least friction (3,000 emails/month free,
no domain required to start):

1. Create an account at <https://resend.com> and generate an **API key**.
2. Supabase dashboard → your project → **Authentication** → **Emails** → **SMTP Settings**
   → *Enable custom SMTP*:

   | Field | Value |
   | --- | --- |
   | Host | `smtp.resend.com` |
   | Port | `465` (SSL) or `587` (STARTTLS) |
   | Username | `resend` |
   | Password | your Resend API key |
   | Sender email | `onboarding@resend.dev` (testing) or `noreply@yourdomain.com` |
   | Sender name | `Forex Academy` |

   SendGrid / Postmark / Mailgun work identically — use their SMTP credentials.

3. **Test the connection** with the dashboard button before leaving the page.
4. **Then** flip `mailer_autoconfirm` back to `false` so addresses are verified:

   ```sql
   -- via the Supabase connector's update_auth_config, not SQL
   -- mailer_autoconfirm: false
   ```

   Do not flip it earlier: with SMTP broken and auto-confirm off, nobody can sign up.

5. Verify end to end by signing out and using **Forgot password** on
   <https://forex-academy-dev940s-projects.vercel.app/login>.

## Using a custom domain

`onboarding@resend.dev` only delivers to the address that owns the Resend account.
To email real users, add and verify your domain in Resend, then set the sender to an
address on that domain. SPF and DKIM records must both verify, or mail lands in spam.

## Until then

- Admins can reset a password manually with the service-role key.
- Treat invite emails as "create the account, then tell the person out-of-band".

## Rate limits worth knowing

`rate_limit_email_sent` is currently `null` (Supabase default, 2/hour). Once SMTP is
live, raise it in **Authentication → Rate Limits** if onboarding many users at once.
