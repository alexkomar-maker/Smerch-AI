# Smerch AI — backend foundation

The Android app is being developed in the GitHub repository. This folder contains the first database migration for the future cloud backend.

## What this migration creates

- User profiles linked to Supabase Auth accounts.
- Private chat lists and chat messages.
- Personal assistants with independent **name** and **job title** fields.
- Per-chat theme settings.
- Rooms with password hashes (never plain-text room passwords).
- Room membership and room messages.
- Row Level Security (RLS) policies for the tables.
- Secure database functions for creating and joining rooms.

Room behavior:
- **Open room:** joined members can send messages.
- **Closed room:** only the room owner can send messages; members can read.

## Setup (when a Supabase project is available)

1. Open the Supabase project dashboard.
2. Open **SQL Editor** and create a new query.
3. Copy the full contents of `migrations/0001_initial_schema.sql` into the editor.
4. Run the query.
5. In **Database → Replication** (or the Realtime settings for your project), enable Realtime for `room_messages` if live room updates are needed.

The migration does not create a Supabase project, register an account, or configure any phone-based login. Supabase Auth settings determine which sign-in methods are available. Email/password authentication can be enabled without making phone login part of the app's sign-in flow, subject to the provider's current account and project requirements.

## Important security notes

- Never put a Supabase `service_role` key, database password, or other server secret in the Android app or this public repository.
- The client app will use only the public publishable/anon key, together with the RLS policies.
- Room passwords are stored as bcrypt hashes and checked by database functions.
- This migration is the backend database foundation. The Android app is not yet connected to it; authentication screens, network calls, and Realtime subscriptions still need to be implemented and tested.
- Do not use a shared personal GigaChat API key for a public multi-user app. GigaChat integration remains a separate later step with its own permitted server-side access model.
