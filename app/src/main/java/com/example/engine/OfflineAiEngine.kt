package com.example.engine

import com.example.data.local.LocalChatMessageEntity

data class GeneratedFileSpec(
    val path: String,
    val language: String,
    val content: String
)

data class GeneratedProjectBundle(
    val name: String,
    val targetType: String,
    val summary: String,
    val files: List<GeneratedFileSpec>,
    val offlineGenerated: Boolean
)

class OfflineAiEngine {

    fun generateOfflineChatReply(
        prompt: String,
        localHistoryMatches: List<LocalChatMessageEntity>
    ): String {
        val lower = prompt.lowercase()
        val memorySection = if (localHistoryMatches.isNotEmpty()) {
            buildString {
                appendLine("\n---")
                appendLine("### Saved On-Device Memory Matches")
                localHistoryMatches.take(3).forEach { hit ->
                    appendLine("- **${hit.providerBadge}**: ${hit.content.take(140).replace("\n", " ")}...")
                }
            }
        } else {
            ""
        }

        val coreReply = when {
            listOf("game", "গেম", "shooter", "platformer", "canvas", "unity", "godot").any { it in lower } -> """
                **[Offline Local Engine]** — Here is a complete, runnable **2D HTML5 Canvas Game** starter you can run immediately in any browser or WebView, or export from the **Code Forge** tab:

                ```html
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>OmniAI Space Striker</title>
                  <style>
                    body { margin: 0; background: #070b16; color: #e2f8ff; font-family: sans-serif; overflow: hidden; }
                    canvas { display: block; margin: 0 auto; background: radial-gradient(circle, #0d1b38 0%, #050811 100%); }
                  </style>
                </head>
                <body>
                  <canvas id="game" width="420" height="700"></canvas>
                  <script>
                    const c = document.getElementById('game'), ctx = c.getContext('2d');
                    let px = 210, score = 0, bullets = [], enemies = [];
                    c.addEventListener('pointermove', e => { px = e.offsetX; });
                    setInterval(() => bullets.push({ x: px, y: 630 }), 220);
                    setInterval(() => enemies.push({ x: Math.random() * 380 + 20, y: -20, vy: 2 + Math.random() * 2 }), 700);
                    function loop() {
                      ctx.clearRect(0, 0, c.width, c.height);
                      ctx.fillStyle = '#00f5d4'; ctx.fillRect(px - 18, 640, 36, 20);
                      bullets.forEach(b => { b.y -= 8; ctx.fillStyle = '#38bdf8'; ctx.fillRect(b.x - 2, b.y, 4, 12); });
                      enemies.forEach(en => {
                        en.y += en.vy; ctx.fillStyle = '#f43f5e'; ctx.beginPath(); ctx.arc(en.x, en.y, 14, 0, Math.PI * 2); ctx.fill();
                        bullets.forEach(b => {
                          if (Math.hypot(b.x - en.x, b.y - en.y) < 16) { en.dead = true; b.dead = true; score += 10; }
                        });
                      });
                      bullets = bullets.filter(b => b.y > -20 && !b.dead);
                      enemies = enemies.filter(en => en.y < 720 && !en.dead);
                      ctx.fillStyle = '#fff'; ctx.font = 'bold 18px sans-serif'; ctx.fillText('SCORE: ' + score, 16, 30);
                      requestAnimationFrame(loop);
                    }
                    loop();
                  </script>
                </body>
                </html>
                ```
                Tip: Open the **Code Forge** tab and select **Game (HTML5 / Kotlin / Godot)** to build multi-file projects offline or online and export as `.zip`!
            """.trimIndent()

            listOf("android", "kotlin", "compose", ".kt", "অ্যাপ").any { it in lower } -> """
                **[Offline Local Engine]** — Here is a clean **Jetpack Compose + MVVM** Kotlin screen template generated offline:

                ```kotlin
                @Composable
                fun FeatureScreen(title: String, items: List<String>, onAction: () -> Unit) {
                    Scaffold(
                        floatingActionButton = {
                            FloatingActionButton(onClick = onAction) {
                                Icon(Icons.Filled.Add, contentDescription = "Create")
                            }
                        }
                    ) { innerPadding ->
                        LazyColumn(
                            contentPadding = innerPadding,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize().padding(16.dp)
                        ) {
                            item { Text(title, style = MaterialTheme.typography.headlineMedium) }
                            items(items) { item ->
                                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(item, modifier = Modifier.padding(16.dp))
                                }
                            }
                        }
                    }
                }
                ```
                Switch to **Code Forge** to scaffold `MainActivity.kt`, `build.gradle.kts`, and `AndroidManifest.xml` together as a downloadable `.zip`!
            """.trimIndent()

            listOf("video", "cartoon", "কার্টুন", "ভিডিও", "animation", "veo", "runway").any { it in lower } -> """
                **[Offline Local Engine]** — Cartoon & Video Production Blueprint for: _"${prompt.take(100)}"_

                1. **Scene 1 (00:00 - 00:04)**: Wide establishing shot, vibrant cel-shaded 3D cartoon style, soft rim lighting, smooth camera push-in.
                2. **Scene 2 (00:04 - 00:09)**: Hero character close-up with expressive motion, dynamic speed lines, particle glow.
                3. **Scene 3 (00:09 - 00:15)**: Climax action sequence + title reveal, 24fps stylized motion blur.

                **Ready-to-use Video Prompt (Veo / Runway / Kling / PixVerse)**:
                > _"Vibrant 3D Pixar-inspired cartoon animation, cinematic lighting, expressive characters, 4K detailed textures, smooth 24fps dolly shot: ${prompt.take(120)}"_

                You can also generate high-resolution cartoon keyframe images in the **Creative Studio** tab when online!
            """.trimIndent()

            listOf("music", "song", "গান", "মিউজিক", "suno", "udio").any { it in lower } -> """
                **[Offline Local Engine]** — Song & Music Arrangement for: _"${prompt.take(100)}"_

                - **Tempo & Key**: 118 BPM • A Minor • Synthwave / Melodic Pop
                - **Chord Progression**: `Am - F - C - G` (Verse) | `F - G - Em - Am` (Chorus)
                - **Suno / Udio Style Tags**: `melodic electronic, warm analog synth, crisp drums, emotional vocal hook`

                **Verse 1**
                Neon skies light up the midnight wire,
                Every spark becomes a rising choir.
                **Chorus**
                We build the future from code and sound,
                No limits hold us to the ground.

                Open **Creative Studio -> Music Lab** to play the live synthesized melody directly offline!
            """.trimIndent()

            listOf("firebase", "supabase", "appwrite", "pocketbase", "mongodb", "convex", "amplify").any { it in lower } -> """
                **[Offline Local Engine]** — Backend & Cloud Integration Guide:
                - **Firebase**: Firestore + Auth + App Check + AI Logic (already active in OmniAI!).
                - **Supabase**: Use `io.github.jan-tennert.supabase:postgrest-kt` + `gotrue-kt` + `storage-kt` with PostgreSQL Row-Level Security (`auth.uid() = user_id`).
                - **Appwrite / PocketBase / Convex / MongoDB Atlas**: Use OkHttp/Ktor REST or official Kotlin SDKs with bearer token auth.
                Open the **AI & Cloud Hub** tab to view setup blueprints or plug in your own endpoint!
            """.trimIndent()

            else -> """
                **[Offline Local Engine]** — Running locally without internet access.

                You asked: _"${prompt.take(180)}"_

                **What I can do right now Offline:**
                - Scaffold multi-file apps, games, and scripts across 60+ extensions (`.kt`, `.java`, `.dart`, `.ts`, `.tsx`, `.py`, `.cpp`, `.rs`, `.go`, `.sol`, `.html`, `AndroidManifest.xml`, `build.gradle.kts`, `package.json`, `pubspec.yaml`, `.svg`) in **Code Forge** and export a real `.zip`.
                - Compose songs, chord charts & play synthesized audio offline in **Creative Studio**.
                - Search your previously saved conversations and projects stored locally in Room.

                Reconnect to the internet (or disable **Offline Mode**) anytime to unlock **Gemini 4 Hydrogen**, **Nano Banana Image Generation**, and **Live Google/Yahoo Web Search**!
            """.trimIndent()
        }

        return coreReply + memorySection
    }

    fun generateOfflineProject(
        projectName: String,
        targetType: String,
        extensionHint: String,
        prompt: String
    ): GeneratedProjectBundle {
        val safeName = projectName.trim().ifBlank { "OmniApp" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        val files = when {
            targetType == "ANDROID_COMPOSE" || extensionHint == ".kt" -> listOf(
                GeneratedFileSpec(
                    path = "app/src/main/java/com/example/MainActivity.kt",
                    language = "kotlin",
                    content = """
                        package com.example

                        import android.os.Bundle
                        import androidx.activity.ComponentActivity
                        import androidx.activity.compose.setContent
                        import androidx.activity.enableEdgeToEdge
                        import androidx.compose.foundation.layout.*
                        import androidx.compose.material3.*
                        import androidx.compose.runtime.*
                        import androidx.compose.ui.Alignment
                        import androidx.compose.ui.Modifier
                        import androidx.compose.ui.unit.dp

                        class MainActivity : ComponentActivity() {
                            override fun onCreate(savedInstanceState: Bundle?) {
                                super.onCreate(savedInstanceState)
                                enableEdgeToEdge()
                                setContent {
                                    MaterialTheme(colorScheme = darkColorScheme()) {
                                        Surface(modifier = Modifier.fillMaxSize()) {
                                            ${safeName}Screen()
                                        }
                                    }
                                }
                            }
                        }

                        @Composable
                        fun ${safeName}Screen() {
                            var count by remember { mutableIntStateOf(0) }
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("$safeName", style = MaterialTheme.typography.headlineLarge)
                                Spacer(Modifier.height(8.dp))
                                Text("${prompt.take(120)}", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(20.dp))
                                Button(onClick = { count++ }) {
                                    Text("Action Count: ${'$'}count")
                                }
                            }
                        }
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "app/src/main/AndroidManifest.xml",
                    language = "xml",
                    content = """
                        <?xml version="1.0" encoding="utf-8"?>
                        <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                            <uses-permission android:name="android.permission.INTERNET" />
                            <application android:label="$safeName" android:theme="@android:style/Theme.Material.NoActionBar">
                                <activity android:name=".MainActivity" android:exported="true">
                                    <intent-filter>
                                        <action android:name="android.intent.action.MAIN" />
                                        <category android:name="android.intent.category.LAUNCHER" />
                                    </intent-filter>
                                </activity>
                            </application>
                        </manifest>
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "app/build.gradle.kts",
                    language = "kotlin",
                    content = """
                        plugins {
                            id("com.android.application")
                            id("org.jetbrains.kotlin.plugin.compose")
                        }
                        android {
                            namespace = "com.example"
                            compileSdk = 36
                            defaultConfig {
                                applicationId = "com.example.${safeName.lowercase()}"
                                minSdk = 24
                                targetSdk = 36
                                versionCode = 1
                                versionName = "1.0"
                            }
                        }
                    """.trimIndent()
                )
            )

            targetType == "FLUTTER" || extensionHint == ".dart" -> listOf(
                GeneratedFileSpec(
                    path = "lib/main.dart",
                    language = "dart",
                    content = """
                        import 'package:flutter/material.dart';

                        void main() => runApp(const ${safeName}App());

                        class ${safeName}App extends StatelessWidget {
                          const ${safeName}App({super.key});
                          @override
                          Widget build(BuildContext context) {
                            return MaterialApp(
                              title: '$safeName',
                              theme: ThemeData.dark(useMaterial3: true),
                              home: const HomePage(),
                            );
                          }
                        }

                        class HomePage extends StatefulWidget {
                          const HomePage({super.key});
                          @override
                          State<HomePage> createState() => _HomePageState();
                        }

                        class _HomePageState extends State<HomePage> {
                          int _counter = 0;
                          @override
                          Widget build(BuildContext context) {
                            return Scaffold(
                              appBar: AppBar(title: const Text('$safeName')),
                              body: Center(child: Text('Counter: ${'$'}_counter\n${prompt.take(80)}', textAlign: TextAlign.center)),
                              floatingActionButton: FloatingActionButton(
                                onPressed: () => setState(() => _counter++),
                                child: const Icon(Icons.add),
                              ),
                            );
                          }
                        }
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "pubspec.yaml",
                    language = "yaml",
                    content = """
                        name: ${safeName.lowercase()}
                        description: ${prompt.take(100)}
                        publish_to: 'none'
                        version: 1.0.0+1
                        environment:
                          sdk: '>=3.3.0 <4.0.0'
                        dependencies:
                          flutter:
                            sdk: flutter
                    """.trimIndent()
                )
            )

            targetType == "GAME_2D" -> listOf(
                GeneratedFileSpec(
                    path = "index.html",
                    language = "html",
                    content = """
                        <!DOCTYPE html>
                        <html lang="en">
                        <head>
                          <meta charset="UTF-8" />
                          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                          <title>$safeName</title>
                          <link rel="stylesheet" href="style.css" />
                        </head>
                        <body>
                          <canvas id="gameCanvas" width="480" height="720"></canvas>
                          <script src="game.js"></script>
                        </body>
                        </html>
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "style.css",
                    language = "css",
                    content = """
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body { background: #060913; display: grid; place-items: center; min-height: 100vh; }
                        canvas { border: 2px solid #00f5d4; border-radius: 14px; background: #0c1428; max-width: 100vw; }
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "game.js",
                    language = "javascript",
                    content = """
                        const canvas = document.getElementById('gameCanvas');
                        const ctx = canvas.getContext('2d');
                        let playerX = 240, score = 0;
                        const orbs = [];
                        canvas.addEventListener('pointermove', e => {
                          const rect = canvas.getBoundingClientRect();
                          playerX = ((e.clientX - rect.left) / rect.width) * canvas.width;
                        });
                        setInterval(() => orbs.push({ x: Math.random() * 440 + 20, y: -10, s: 3 + Math.random() * 2 }), 650);
                        function update() {
                          ctx.clearRect(0, 0, canvas.width, canvas.height);
                          ctx.fillStyle = '#00f5d4';
                          ctx.fillRect(playerX - 24, 650, 48, 16);
                          for (const o of orbs) {
                            o.y += o.s;
                            ctx.fillStyle = '#38bdf8';
                            ctx.beginPath(); ctx.arc(o.x, o.y, 12, 0, Math.PI * 2); ctx.fill();
                            if (o.y > 640 && o.y < 670 && Math.abs(o.x - playerX) < 34) {
                              o.caught = true; score += 10;
                            }
                          }
                          for (let i = orbs.length - 1; i >= 0; i--) {
                            if (orbs[i].caught || orbs[i].y > 740) orbs.splice(i, 1);
                          }
                          ctx.fillStyle = '#fff';
                          ctx.font = 'bold 20px sans-serif';
                          ctx.fillText('$safeName • Score: ' + score, 16, 34);
                          requestAnimationFrame(update);
                        }
                        update();
                    """.trimIndent()
                )
            )

            targetType == "WEB_APP" || extensionHint in listOf(".ts", ".tsx", ".js", ".jsx", ".html") -> listOf(
                GeneratedFileSpec(
                    path = "package.json",
                    language = "json",
                    content = """
                        {
                          "name": "${safeName.lowercase()}",
                          "version": "1.0.0",
                          "private": true,
                          "scripts": { "dev": "vite", "build": "vite build" },
                          "dependencies": { "react": "^19.0.0", "react-dom": "^19.0.0" }
                        }
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "src/App.tsx",
                    language = "tsx",
                    content = """
                        import React, { useState } from 'react';

                        export default function App() {
                          const [items, setItems] = useState<string[]>(['OmniAI Ready']);
                          const [input, setInput] = useState('');
                          return (
                            <main style={{ padding: 24, fontFamily: 'system-ui', background: '#090d16', color: '#f8fafc', minHeight: '100vh' }}>
                              <h1>$safeName</h1>
                              <p>${prompt.take(120)}</p>
                              <div style={{ display: 'flex', gap: 8, marginTop: 16 }}>
                                <input value={input} onChange={e => setInput(e.target.value)} placeholder="Add item..." />
                                <button onClick={() => { if (input.trim()) { setItems([...items, input.trim()]); setInput(''); } }}>Add</button>
                              </div>
                              <ul>{items.map((it, idx) => <li key={idx}>{it}</li>)}</ul>
                            </main>
                          );
                        }
                    """.trimIndent()
                ),
                GeneratedFileSpec(
                    path = "index.html",
                    language = "html",
                    content = """
                        <!doctype html>
                        <html lang="en">
                          <head><meta charset="UTF-8" /><title>$safeName</title></head>
                          <body><div id="root"></div><script type="module" src="/src/main.tsx"></script></body>
                        </html>
                    """.trimIndent()
                )
            )

            else -> {
                val ext = extensionHint.ifBlank { ".py" }
                val fileName = if (ext.contains('.')) {
                    if (ext.startsWith(".")) "main$ext" else ext
                } else {
                    "main.$ext"
                }
                listOf(
                    GeneratedFileSpec(
                        path = fileName,
                        language = ext.removePrefix("."),
                        content = buildExtensionStarter(fileName, ext, safeName, prompt)
                    ),
                    GeneratedFileSpec(
                        path = "README.md",
                        language = "markdown",
                        content = "# $safeName\n\nGenerated offline by **OmniAI Local Engine**.\n\nPrompt: $prompt\n"
                    )
                )
            }
        }

        return GeneratedProjectBundle(
            name = safeName,
            targetType = targetType,
            summary = "[Offline Local Engine] Generated ${files.size} files for $safeName ($targetType).",
            files = files,
            offlineGenerated = true
        )
    }

    private fun buildExtensionStarter(fileName: String, ext: String, name: String, prompt: String): String {
        return when (ext.lowercase()) {
            ".py" -> "# $name — $prompt\ndef main():\n    print('Running $name')\n\nif __name__ == '__main__':\n    main()\n"
            ".rs" -> "// $name — $prompt\nfn main() {\n    println!(\"Running $name\");\n}\n"
            ".go" -> "// $name — $prompt\npackage main\nimport \"fmt\"\nfunc main() {\n    fmt.Println(\"Running $name\")\n}\n"
            ".cpp", ".cc", ".cxx" -> "// $name — $prompt\n#include <iostream>\nint main() {\n    std::cout << \"Running $name\" << std::endl;\n    return 0;\n}\n"
            ".c" -> "// $name — $prompt\n#include <stdio.h>\nint main(void) {\n    printf(\"Running $name\\n\");\n    return 0;\n}\n"
            ".java" -> "// $name — $prompt\npublic class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Running $name\");\n    }\n}\n"
            ".cs" -> "// $name — $prompt\nusing System;\nclass Program {\n    static void Main() => Console.WriteLine(\"Running $name\");\n}\n"
            ".swift" -> "// $name — $prompt\nimport Foundation\nprint(\"Running $name\")\n"
            ".sql" -> "-- $name — $prompt\nCREATE TABLE IF NOT EXISTS items (\n  id INTEGER PRIMARY KEY AUTOINCREMENT,\n  title TEXT NOT NULL,\n  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP\n);\n"
            ".sol" -> "// SPDX-License-Identifier: MIT\npragma solidity ^0.8.24;\ncontract $name {\n    string public note = \"${prompt.take(60)}\";\n}\n"
            ".svg" -> "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 256 256\">\n  <rect width=\"256\" height=\"256\" rx=\"32\" fill=\"#081327\"/>\n  <circle cx=\"128\" cy=\"128\" r=\"72\" fill=\"none\" stroke=\"#00F5D4\" stroke-width=\"12\"/>\n</svg>\n"
            else -> "// File: $fileName\n// Project: $name\n// Prompt: $prompt\n// Generated by OmniAI Offline Engine\n"
        }
    }
}
