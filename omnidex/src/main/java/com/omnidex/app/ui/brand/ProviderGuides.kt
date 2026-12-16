package com.omnidex.app.ui.brand

import com.omnidex.app.domain.EntryCategories
import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.ServiceProfiles

/** Human explanation shown on the provider page. */
data class ProviderGuide(
    val summary: String,
    val steps: List<String>,
    val note: String? = null
)

object ProviderGuides {
    fun guideFor(brand: Brand): ProviderGuide = curated[brand.id] ?: fallback(brand)

    private fun guide(summary: String, vararg steps: String, note: String? = null) =
        ProviderGuide(summary, steps.toList(), note)

    private val curated: Map<String, ProviderGuide> = mapOf(
        "opencode" to guide(
            "OpenCode is an open-source coding agent. OpenCode Zen provides managed model access through an API key for the CLI, editor integrations and the desktop app.",
            "Open the OpenCode console and sign in.",
            "Create an API key for Zen (or the provider you use with OpenCode).",
            "Copy the key and paste it into OmniDex.",
            "Record the model provider or workspace in the entry if you use more than one."
        ),
        "openai" to guide(
            "OpenAI's API powers GPT models, embeddings, images and audio. Keys are scoped to a project or user and are billed per request.",
            "Open the OpenAI platform API keys page.",
            "Create a project key (recommended) and copy it once — it starts with sk-.",
            "Paste it into OmniDex, add the project or organisation ID if you use one.",
            "Verify before saving to confirm the key can list models.",
            note = "Project keys are safer than legacy user keys. Revoke any key you paste into a shared machine."
        ),
        "anthropic" to guide(
            "Anthropic's API serves the Claude model family for text, tool use and long-context tasks. Keys are issued per workspace.",
            "Open the Anthropic console API keys page.",
            "Create a key and copy the sk-ant- value.",
            "Paste it into OmniDex and add the workspace ID if needed.",
            "Verify to test it against the Models endpoint.",
            note = "Workspace keys keep billing and limits separated between projects."
        ),
        "gemini" to guide(
            "Google Gemini offers AI Studio API keys for quick starts and Vertex AI service accounts for production workloads.",
            "Open Google AI Studio and create an API key, or create a service account in Google Cloud for Vertex.",
            "Copy the AIza… key, or download the service-account JSON.",
            "Choose the matching entry type in OmniDex.",
            "Verify with a live call to the models endpoint.",
            note = "AI Studio keys are simplest for prototypes; Vertex service accounts fit controlled production access."
        ),
        "github" to guide(
            "GitHub tokens authorise API calls, git over HTTPS, Actions and app integrations. Fine-grained tokens are scoped to one owner and selected permissions.",
            "Open GitHub Settings → Developer settings → Personal access tokens.",
            "Create a fine-grained token (preferred) or a classic token with the scopes you need.",
            "Copy the ghp_… or github_pat_… value and paste it into OmniDex.",
            "Verify to call /user and confirm the token is valid.",
            note = "Fine-grained tokens expire by default. Keep the expiry date in the entry so OmniDex can warn you."
        ),
        "aws" to guide(
            "AWS access keys authenticate IAM users and roles for the CLI, SDKs and infrastructure tools. A key pair has an access key ID and a secret access key.",
            "Open the IAM console → Users → Security credentials.",
            "Create an access key for a user with only the policies it needs.",
            "Copy the access key ID and secret access key; store the secret in OmniDex and keep the ID in the extras.",
            "Record the region so the CLI entry is complete.",
            note = "Prefer IAM roles or SSO over long-lived access keys. Never use the root account for automation."
        ),
        "stripe" to guide(
            "Stripe secret and restricted keys authorise charges, customers, payouts and webhook management. Publishable keys are public and cannot call the secret API.",
            "Open the Stripe dashboard → Developers → API keys.",
            "Create a restricted key with the resources your integration needs, or copy the secret key for a test account.",
            "Paste the sk_… or rk_… value into OmniDex.",
            "Verify against /v1/balance to confirm the key is live.",
            note = "Use test-mode keys while developing. A key that only needs read access should not be allowed to create charges."
        ),
        "slack" to guide(
            "Slack tokens let an app post messages, read channels or open Socket Mode connections. Bot tokens (xoxb-) are the usual choice.",
            "Open api.slack.com/apps and select your app.",
            "Add the scopes you need under OAuth & Permissions, then install the app to the workspace.",
            "Copy the Bot User OAuth Token or create an incoming webhook URL.",
            "Verify with auth.test before saving.",
            note = "Incoming webhooks are single-channel and cannot read anything. Store them as a Link entry."
        ),
        "discord" to guide(
            "Discord bot tokens run bots, while webhook URLs post into a single channel. Apps are created in the Developer Portal.",
            "Open the Discord Developer Portal and select your application.",
            "Create a bot and copy its token, or create a channel webhook and copy the URL.",
            "Paste the value into OmniDex and choose Token or Link.",
            "Verify with /users/@me for a bot token.",
            note = "Treat a bot token as full bot access. Webhooks are channel-scoped and easier to rotate."
        ),
        "spotify" to guide(
            "Spotify's Web API exposes playlists, playback, search and user libraries through OAuth. Client credentials work for app-only calls; user flows need a redirect URI.",
            "Open the Spotify Developer Dashboard and create an app.",
            "Copy the Client ID and, if your flow needs it, the Client Secret.",
            "Paste them into OmniDex and add the redirect URI if you use one.",
            note = "PKCE flows do not use a client secret, which is the safer choice for mobile and browser apps."
        ),
        "supabase" to guide(
            "Supabase provides Postgres, auth, storage and realtime APIs. The anon key is public and protected by row-level security; the service-role key bypasses RLS.",
            "Open your Supabase project → Settings → API.",
            "Copy the project URL and either the anon key or service-role key.",
            "Paste the key into OmniDex and add the project URL under provider fields.",
            "Verify against the REST endpoint for that project.",
            note = "Service-role keys must stay server-side. Never ship them in a client app."
        ),
        "firebase" to guide(
            "Firebase uses service-account JSON for the Admin SDK, web API keys for client SDKs and App Check tokens for attestation.",
            "Open the Firebase console → Project settings → Service accounts.",
            "Generate a new private key and download the JSON, or copy the Web API key.",
            "Paste the JSON or key into OmniDex and choose the matching type.",
            note = "Service-account JSON contains a private key. Keep it out of source control and rotate it if leaked."
        ),
        "vercel" to guide(
            "Vercel access tokens deploy projects, read logs and manage domains through the REST API.",
            "Open Vercel Account Settings → Tokens.",
            "Create a token, choose its scope and expiry, and copy it.",
            "Paste it into OmniDex and add the team slug if needed.",
            "Verify against the user endpoint."
        ),
        "cloudflare" to guide(
            "Cloudflare API tokens manage DNS, Workers, R2 and account settings. Global API keys are legacy and grant broad access.",
            "Open the Cloudflare dashboard → My Profile → API Tokens.",
            "Create a scoped token with only the permissions you need.",
            "Copy it into OmniDex and add the account or zone ID if needed.",
            "Verify with the token-verification endpoint.",
            note = "Prefer scoped tokens with an expiry over the global API key."
        ),
        "twilio" to guide(
            "Twilio credentials send SMS, calls and WhatsApp messages and manage phone numbers. An Account SID plus Auth Token authenticates the account.",
            "Open the Twilio Console dashboard.",
            "Copy the Account SID and Auth Token, or create an API key pair.",
            "Paste the token into OmniDex and store the Account SID in provider fields.",
            note = "API keys can be revoked individually; the primary Auth Token rotates the whole account."
        ),
        "huggingface" to guide(
            "Hugging Face tokens access models, datasets, inference endpoints and private repositories.",
            "Open Hugging Face Settings → Access Tokens.",
            "Create a token with read or write scope as needed.",
            "Paste it into OmniDex and verify with whoami.",
            note = "Use read tokens for inference-only jobs and rotate write tokens after use."
        ),
        "openrouter" to guide(
            "OpenRouter routes requests across many model providers with one API key and unified billing.",
            "Open openrouter.ai/keys and create a key.",
            "Copy it into OmniDex.",
            "Verify against the key endpoint.",
            note = "Set a credit limit on the key so a leaked token cannot spend without bound."
        ),
        "figma" to guide(
            "Figma personal access tokens read files, comments and team data through the REST API.",
            "Open Figma Settings → Security → Personal access tokens.",
            "Create a token with the scopes you need.",
            "Paste it into OmniDex.",
            note = "Tokens act as you. Prefer a dedicated service account for automation."
        ),
        "notion" to guide(
            "Notion integration tokens read and write pages and databases that the integration has been shared with.",
            "Open notion.so/my-integrations and create an integration.",
            "Copy the internal integration token.",
            "Share the target pages or databases with the integration.",
            "Paste the token into OmniDex.",
            note = "The token alone is not enough — each page must be explicitly shared with the integration."
        ),
        "mongodb" to guide(
            "MongoDB Atlas connection strings and API keys access clusters, backups and organisation settings.",
            "Open MongoDB Atlas → Database → Connect for a connection string.",
            "Or create an organisation/project API key under Access Manager.",
            "Paste the string or key into OmniDex and record the cluster host.",
            note = "Restrict database users to the smallest role and network range you can."
        ),
        "paypal" to guide(
            "PayPal REST credentials authorise payments, subscriptions, payouts and disputes. Sandbox and live credentials are separate.",
            "Open the PayPal Developer Dashboard → Apps & Credentials.",
            "Create an app in Sandbox or Live mode.",
            "Copy the Client ID and Secret.",
            "Paste the secret into OmniDex and keep the Client ID in provider fields.",
            note = "Start in Sandbox. Live credentials can move real money."
        ),
        "telegram" to guide(
            "Telegram bot tokens control a bot's messages, updates and inline mode.",
            "Open @BotFather in Telegram.",
            "Send /newbot, follow the prompts and copy the token.",
            "Paste it into OmniDex.",
            note = "Anyone with the token controls the bot. Revoke it with /revoke if it leaks."
        ),
        "groq" to guide(
            "Groq serves fast inference for open models through an OpenAI-compatible API.",
            "Open console.groq.com/keys.",
            "Create an API key and copy it.",
            "Paste it into OmniDex and verify against the models endpoint."
        ),
        "deepseek" to guide(
            "DeepSeek provides chat and reasoning models through an OpenAI-compatible API.",
            "Open platform.deepseek.com/api_keys.",
            "Create an API key and copy it.",
            "Paste it into OmniDex and verify against the models endpoint."
        ),
        "mistral" to guide(
            "Mistral AI exposes chat, embedding and OCR models through its API.",
            "Open console.mistral.ai/api-keys.",
            "Create a key and copy it.",
            "Paste it into OmniDex and verify against the models endpoint."
        ),
        "cohere" to guide(
            "Cohere provides language models for generation, classification, embeddings and reranking.",
            "Open dashboard.cohere.com/api-keys.",
            "Create a key and copy it.",
            "Paste it into OmniDex and verify against the models endpoint."
        ),
        "xai" to guide(
            "xAI's API serves Grok models with an OpenAI-style interface.",
            "Open console.x.ai and create an API key.",
            "Copy it into OmniDex and verify against the models endpoint."
        ),
        "n8n" to guide(
            "n8n is a self-hosted or cloud automation tool. API keys let external systems trigger workflows.",
            "Open your n8n instance → Settings → API.",
            "Create an API key and copy it.",
            "Paste it into OmniDex and record the instance URL."
        ),
        "openstreetmap" to guide(
            "OpenStreetMap's Nominatim and editing APIs identify applications with an access token or app registration.",
            "Open your OpenStreetMap account preferences → OAuth applications.",
            "Register an application or create a token.",
            "Paste it into OmniDex and record the application URL."
        )
    )

    private fun fallback(brand: Brand): ProviderGuide {
        val types = runCatching {
            ServiceProfiles.typesFor(brand.id, brand.category)
                .joinToString(", ") { it.label.lowercase() }
        }.getOrDefault("api key")
        val kind = when (brand.category) {
            EntryCategories.AI -> "an AI model or API platform"
            EntryCategories.MUSIC -> "a music or audio API platform"
            EntryCategories.CLOUD -> "a cloud infrastructure provider"
            EntryCategories.DEV -> "a developer tool or code platform"
            EntryCategories.PAYMENTS -> "a payments platform"
            EntryCategories.COMMS -> "a messaging or communication service"
            EntryCategories.DATA -> "a database or data service"
            EntryCategories.DESIGN -> "a design or productivity service"
            EntryCategories.SECURITY -> "a security service"
            else -> "a web service"
        }
        return ProviderGuide(
            summary = "${brand.name} is $kind. OmniDex stores its $types credential so you can copy it, verify it and keep track of where it is used.",
            steps = listOf(
                "Open the ${brand.name} console or developer settings.",
                "Create the $types with the smallest permissions you need.",
                "Copy the value — some providers only show a secret once.",
                "Paste it into OmniDex and tap Verify before saving if the provider supports it."
            ),
            note = "Rotate the credential from the provider's console if it is ever exposed, then update this entry."
        )
    }
}
