# Smerch AI server-side AI gateway

## Selected provider and model

The initial provider is **GroqCloud** with **OpenAI GPT-OSS 120B** (`openai/gpt-oss-120b`).

Why this model/provider:
- Groq publishes a Free plan with a base allowance for this model of **10 requests per minute, 100 requests per day, 8,000 tokens per minute and 200,000 tokens per day**. Exact account limits can differ; check the Limits page in the Groq Console. Limits are shared at organization level across all keys and Smerch users.
- GPT-OSS 120B is listed as a production model, not a preview model.
- Groq's agreement permits API integration into a Customer Application and availability to End Users, while the account itself must not be resold or leased. The account holder must be at least 18 years old.
- Groq says it does not use inputs or outputs for model training unless the customer explicitly permits or instructs it. Limited processing may still occur to provide and protect the service; review the agreement and data controls.

## Function

`functions/smerch-chat/index.ts` is a server-side proxy. It requires a Supabase-authenticated request, accepts a short message history, calls Groq from the server, and keeps the Groq API key out of the APK and public repository.

## Setup after Supabase project exists

1. Deploy `migrations/0001_initial_schema.sql`.
2. Deploy this Edge Function.
3. Add the Groq key as a function secret named `GROQ_API_KEY`; never commit the value.
4. Configure usage monitoring and per-user throttling before inviting other people.
5. Connect the Android app after the project URL and public publishable key are configured.

The Android app is not yet connected to this function. Do not paste the Groq key into Android source code, GitHub, or chat. Groq's Cloud Services require the account holder to be 18 or older.

## Quota and privacy notes

Free quotas are not a guaranteed allowance per user. All users of one deployment share the organization's model limits. If the quota is exhausted, the function returns a friendly rate-limit message. Review the current Groq rate-limit page and Services Agreement before a public release.
