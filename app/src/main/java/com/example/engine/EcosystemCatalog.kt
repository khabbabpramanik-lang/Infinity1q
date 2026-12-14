package com.example.engine

data class EcosystemItem(
    val id: String,
    val name: String,
    val category: String,
    val summary: String,
    val webUrl: String,
    val defaultEndpoint: String,
    val defaultModel: String,
    val protocol: String,
    val builtInActive: Boolean = false
)

object EcosystemCatalog {
    val categories = listOf(
        "All",
        "LLM",
        "Cloud & DB",
        "Image & Design",
        "Video & Cartoon",
        "Music & Voice",
        "App Builders"
    )

    val supportedExtensions = listOf(
        ".kt", ".java", ".dart", ".js", ".jsx", ".ts", ".tsx", ".html", ".css", ".scss",
        ".py", ".cpp", ".c", ".cs", ".swift", ".go", ".rs", ".rb", ".php", ".sh",
        ".sql", ".r", ".jl", ".lua", ".scala", ".hs", ".ex", ".clj", ".vb", ".asm",
        ".zig", ".nim", ".sol", ".move", ".cairo", ".xml", ".svg",
        "AndroidManifest.xml", "build.gradle.kts", "package.json", "pubspec.yaml"
    )

    val items = listOf(
        // Built-in Active AI
        EcosystemItem(
            id = "gemini_4",
            name = "Google Gemini 4 Series (Hydrogen & Argon)",
            category = "LLM",
            summary = "Built-in active via Firebase AI Logic with App Check & 3.5 Flash-Lite failover.",
            webUrl = "https://aistudio.google.com",
            defaultEndpoint = "built-in://firebase-ai",
            defaultModel = "gemini-4-hydrogen",
            protocol = "BUILTIN",
            builtInActive = true
        ),
        EcosystemItem(
            id = "imagefx_nanobanana",
            name = "Google ImageFX / Nano Banana 2.1",
            category = "Image & Design",
            summary = "Built-in active runtime image & cartoon generator inside Creative Studio.",
            webUrl = "https://labs.google/fx",
            defaultEndpoint = "built-in://nano-banana",
            defaultModel = "gemini-nano-banana-2.1",
            protocol = "BUILTIN",
            builtInActive = true
        ),
        // Cloud & Databases
        EcosystemItem(
            id = "firebase_suite",
            name = "Firebase (Firestore, Auth, Functions, RTDB, Storage)",
            category = "Cloud & DB",
            summary = "Firestore + Google Sign-In + App Check active; RTDB/Functions/Storage scaffold ready.",
            webUrl = "https://console.firebase.google.com",
            defaultEndpoint = "https://firestore.googleapis.com",
            defaultModel = "firebase-sdk",
            protocol = "CUSTOM_REST",
            builtInActive = true
        ),
        EcosystemItem(
            id = "supabase",
            name = "Supabase (PostgreSQL, Auth, Storage, Edge Functions)",
            category = "Cloud & DB",
            summary = "Open-source Postgres + REST/Auth/Storage connector & Kotlin scaffold.",
            webUrl = "https://supabase.com",
            defaultEndpoint = "https://YOUR_PROJECT.supabase.co/rest/v1",
            defaultModel = "postgrest",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "appwrite",
            name = "Appwrite",
            category = "Cloud & DB",
            summary = "Backend-as-a-service for Auth, Databases, Storage & Functions.",
            webUrl = "https://appwrite.io",
            defaultEndpoint = "https://cloud.appwrite.io/v1",
            defaultModel = "appwrite-v1",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "pocketbase",
            name = "PocketBase",
            category = "Cloud & DB",
            summary = "Single-file SQLite + Realtime + Auth backend for mobile & web.",
            webUrl = "https://pocketbase.io",
            defaultEndpoint = "http://127.0.0.1:8090/api",
            defaultModel = "pocketbase-api",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "aws_amplify",
            name = "AWS Amplify",
            category = "Cloud & DB",
            summary = "AWS Cognito, AppSync GraphQL, S3 & Lambda scaffolding.",
            webUrl = "https://aws.amazon.com/amplify/",
            defaultEndpoint = "https://api.aws.amazon.com",
            defaultModel = "amplify-gen2",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "convex",
            name = "Convex",
            category = "Cloud & DB",
            summary = "Reactive TypeScript backend & real-time database queries.",
            webUrl = "https://www.convex.dev",
            defaultEndpoint = "https://YOUR_DEPLOYMENT.convex.cloud/api",
            defaultModel = "convex-query",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "mongodb_atlas",
            name = "MongoDB Atlas",
            category = "Cloud & DB",
            summary = "Document database + Atlas App Services & vector search.",
            webUrl = "https://www.mongodb.com/atlas",
            defaultEndpoint = "https://data.mongodb-api.com/app/YOUR_APP/endpoint/data/v1",
            defaultModel = "atlas-data-api",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "auth0_clerk",
            name = "Auth0 & Clerk Identity",
            category = "Cloud & DB",
            summary = "Enterprise OAuth2 / OIDC, JWT & passkey authentication connectors.",
            webUrl = "https://auth0.com",
            defaultEndpoint = "https://YOUR_DOMAIN.auth0.com/oauth/token",
            defaultModel = "oidc-pkce",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "maps_mapbox",
            name = "Google Maps Platform & Mapbox",
            category = "Cloud & DB",
            summary = "Interactive maps, geocoding, routes & vector tile integration.",
            webUrl = "https://developers.google.com/maps",
            defaultEndpoint = "https://maps.googleapis.com/maps/api",
            defaultModel = "maps-compose",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "cloudinary_imagekit",
            name = "Cloudinary & ImageKit",
            category = "Cloud & DB",
            summary = "Media CDN, instant image/video transformations & upload pipelines.",
            webUrl = "https://cloudinary.com",
            defaultEndpoint = "https://api.cloudinary.com/v1_1/YOUR_CLOUD/image/upload",
            defaultModel = "media-cdn",
            protocol = "CUSTOM_REST"
        ),
        // LLMs
        EcosystemItem(
            id = "openai_gpt",
            name = "OpenAI (ChatGPT / GPT Series)",
            category = "LLM",
            summary = "Plug in any OpenAI API key or compatible endpoint directly.",
            webUrl = "https://chatgpt.com",
            defaultEndpoint = "https://api.openai.com/v1/chat/completions",
            defaultModel = "gpt-4o",
            protocol = "OPENAI_COMPATIBLE"
        ),
        EcosystemItem(
            id = "anthropic_claude",
            name = "Anthropic (Claude Series)",
            category = "LLM",
            summary = "Claude coding & reasoning connector via OpenAI-compatible/gateway REST.",
            webUrl = "https://claude.ai",
            defaultEndpoint = "https://api.anthropic.com/v1/messages",
            defaultModel = "claude-sonnet-4",
            protocol = "CUSTOM_REST"
        ),
        EcosystemItem(
            id = "groq",
            name = "Groq Ultra-Fast LPU",
            category = "LLM",
            summary = "Sub-second inference for Llama & Qwen via OpenAI-compatible endpoint.",
            webUrl = "https://groq.com",
            defaultEndpoint = "https://api.groq.com/openai/v1/chat/completions",
            defaultModel = "llama-3.3-70b-versatile",
            protocol = "OPENAI_COMPATIBLE"
        ),
        EcosystemItem(
            id = "xai_grok",
            name = "xAI (Grok Series)",
            category = "LLM",
            summary = "Grok reasoning & real-time chat connector.",
            webUrl = "https://grok.com",
            defaultEndpoint = "https://api.x.ai/v1/chat/completions",
            defaultModel = "grok-3",
            protocol = "OPENAI_COMPATIBLE"
        ),
        EcosystemItem(
            id = "deepseek",
            name = "DeepSeek Series",
            category = "LLM",
            summary = "DeepSeek V4/R1 coding & math connector.",
            webUrl = "https://chat.deepseek.com",
            defaultEndpoint = "https://api.deepseek.com/v1/chat/completions",
            defaultModel = "deepseek-chat",
            protocol = "OPENAI_COMPATIBLE"
        ),
        EcosystemItem(
            id = "meta_llama_qwen",
            name = "Meta Llama & Alibaba Qwen (Local Ollama / Cloud)",
            category = "LLM",
            summary = "Run local offline/LAN models via Ollama or cloud OpenRouter.",
            webUrl = "https://ollama.com",
            defaultEndpoint = "http://127.0.0.1:11434/api/chat",
            defaultModel = "qwen2.5-coder:7b",
            protocol = "OLLAMA_LOCAL"
        ),
        EcosystemItem(
            id = "perplexity_notebooklm",
            name = "Perplexity AI & NotebookLM",
            category = "LLM",
            summary = "Live search-cited research (built-in via Search Mode) & document synthesis.",
            webUrl = "https://www.perplexity.ai",
            defaultEndpoint = "https://api.perplexity.ai/chat/completions",
            defaultModel = "sonar-pro",
            protocol = "OPENAI_COMPATIBLE"
        ),
        // Image & Design
        EcosystemItem(
            id = "leonardo_ideogram",
            name = "Leonardo.Ai, Ideogram, Designer, Playground & Canva",
            category = "Image & Design",
            summary = "Graphic design, typography art, game assets & studio remix workflows.",
            webUrl = "https://leonardo.ai",
            defaultEndpoint = "https://cloud.leonardo.ai/api/rest/v1/generations",
            defaultModel = "leonardo-phoenix",
            protocol = "CUSTOM_REST"
        ),
        // Video & Cartoon
        EcosystemItem(
            id = "video_suite",
            name = "Google Flow/Veo, Runway, Kling, PixVerse, Hailuo & CapCut",
            category = "Video & Cartoon",
            summary = "Storyboard director + camera prompt packs + HTML5/WebGL cartoon export.",
            webUrl = "https://labs.google/fx",
            defaultEndpoint = "https://api.runwayml.com/v1",
            defaultModel = "veo-video-director",
            protocol = "CUSTOM_REST"
        ),
        // Music & Voice
        EcosystemItem(
            id = "music_voice_suite",
            name = "Suno, Udio, ElevenMusic & ElevenLabs",
            category = "Music & Voice",
            summary = "Lyrics, chords, style prompt builder + on-device PCM synth preview.",
            webUrl = "https://suno.com",
            defaultEndpoint = "https://api.elevenlabs.io/v1",
            defaultModel = "eleven_multilingual_v2",
            protocol = "CUSTOM_REST"
        ),
        // App Builders
        EcosystemItem(
            id = "app_builders",
            name = "Google AI Studio, Lovable, Bolt.new, v0 & Replit",
            category = "App Builders",
            summary = "Full multi-file app & game generation with real .zip export in Code Forge.",
            webUrl = "https://lovable.dev",
            defaultEndpoint = "built-in://code-forge",
            defaultModel = "omni-code-forge",
            protocol = "BUILTIN",
            builtInActive = true
        )
    )
}
