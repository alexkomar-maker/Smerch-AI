# Smerch AI server-side AI gateway

## Selected model

The initial provider is **Google Gemini 3.5 Flash-Lite** (`gemini-3.5-flash-lite`).

Why this model:
- Lightweight and designed for lower-cost, high-volume requests.
- Free-tier access is available only to eligible projects; exact quotas vary and can change.
- A single deployed project shares its quota across all Smerch users.
- Google AI Studio free-tier content may be used to improve Google products. Do not send passwords, payment details, private documents, or other sensitive information through the free tier.

## Function

`functions/smerch-chat/index.ts` is a server-side proxy. It requires a Supabase-authenticated request, accepts a short message history, calls Gemini on the server, and keeps the Gemini API key out of the APK and public repository.

## Setup after Supabase project exists

1. Deploy `migrations/0001_initial_schema.sql`.
2. Deploy this Edge Function.
3. Add the Gemini key as a function secret named `GEMINI_API_KEY`; never commit the value.
4. Configure usage monitoring and per-user throttling before inviting other people.
5. Connect the Android app after the project URL and public publishable key are configured.

The Android app is not yet connected to this function. Do not paste the Gemini key into Android source code, GitHub, or chat.

## Quota and privacy notes

Free quotas are variable, project-level limits, not a guaranteed allowance per user. All users of one deployment share the project's allowance. Free-tier content handling terms may differ from paid-tier terms. Review Google's current terms and the quota page in AI Studio before using real personal conversations or sharing the app publicly.
