package com.example.ui.screens

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.FormattedMessageBody
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.OmniViewModel
import com.google.firebase.ai.type.AspectRatio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreativeStudioScreen(
    viewModel: OmniViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val mediaDirectorState by viewModel.mediaDirectorState.collectAsStateWithLifecycle()
    val isPlayingSynth by viewModel.isPlayingSynth.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) }
    var artPrompt by remember { mutableStateOf("") }
    var selectedAspect by remember { mutableStateOf(AspectRatio.SQUARE_1x1) }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var videoPrompt by remember { mutableStateOf("") }
    var musicPrompt by remember { mutableStateOf("") }
    var selectedScale by remember { mutableStateOf("Cyber Synth") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src)
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                referenceBitmap = bmp
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_media_1797036084468),
                contentDescription = "Creative Studio illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.9f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Creative Media Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Image & Cartoon Art • Video Director • Playable Music Lab",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Image & Cartoon") },
                icon = { Icon(Icons.Filled.Brush, contentDescription = null) }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Video Lab") },
                icon = { Icon(Icons.Filled.Movie, contentDescription = null) }
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("Music Lab") },
                icon = { Icon(Icons.Filled.MusicNote, contentDescription = null) }
            )
        }

        when (activeTab) {
            0 -> {
                Text(
                    text = "Powered by Nano Banana 2.1 (ImageFX Engine)",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        AspectRatio.SQUARE_1x1 to "1:1 Square",
                        AspectRatio.LANDSCAPE_16x9 to "16:9 Cinema",
                        AspectRatio.PORTRAIT_3x4 to "3:4 Poster",
                        AspectRatio.LANDSCAPE_4x3 to "4:3 Art"
                    ).forEach { (ratio, label) ->
                        FilterChip(
                            selected = selectedAspect == ratio,
                            onClick = { selectedAspect = ratio },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (referenceBitmap == null) "Optional: Pick Reference Photo to Edit"
                        else "Reference Photo Attached (Tap to Change)"
                    )
                }

                OutlinedTextField(
                    value = artPrompt,
                    onValueChange = { artPrompt = it },
                    label = { Text("Describe Image or Cartoon Scene") },
                    placeholder = { Text("e.g. Futuristic 3D Pixar-style Bengali robot hero in Dhaka cyberpunk city") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_prompt_input")
                )

                Button(
                    onClick = { viewModel.generateStudioImage(artPrompt, selectedAspect, referenceBitmap) },
                    enabled = artPrompt.isNotBlank() && imageGenState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_image_button")
                ) {
                    Text(if (imageGenState is AiTaskState.Loading) "Synthesizing (30-60s)..." else "Generate Image / Cartoon")
                }

                when (val st = imageGenState) {
                    is AiTaskState.Loading -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
                                Text("Generating artwork with Nano Banana 2.1...")
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Image(
                                    bitmap = st.data.asImageBitmap(),
                                    contentDescription = "Generated AI Artwork",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        saveBitmapToGallery(context, st.data)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.SaveAlt, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save PNG to Gallery")
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = st.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    else -> Unit
                }
            }

            1 -> {
                Text(
                    text = "Video & Cartoon Storyboard Director (Veo / Runway / Kling / CapCut)",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = videoPrompt,
                    onValueChange = { videoPrompt = it },
                    label = { Text("Video / Cartoon Concept") },
                    placeholder = { Text("e.g. A 30-second animated adventure cartoon about a young inventor") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.generateMediaDirectorScript("VIDEO", videoPrompt) },
                    enabled = videoPrompt.isNotBlank() && mediaDirectorState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Generate Scene Script & Camera Prompts")
                }
                MediaDirectorOutputView(mediaDirectorState)
            }

            2 -> {
                Text(
                    text = "Songwriting & Offline Playable Synthesizer",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("Cyber Synth", "Lo-Fi Chill", "8-Bit Game", "Cartoon Bounce").forEach { style ->
                        FilterChip(
                            selected = selectedScale == style,
                            onClick = { selectedScale = style },
                            label = { Text(style) }
                        )
                    }
                }
                Button(
                    onClick = { viewModel.togglePlaySynth(118, selectedScale) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_synth_button")
                ) {
                    Icon(
                        if (isPlayingSynth) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isPlayingSynth) "Playing $selectedScale..." else "Play Live Audio Preview ($selectedScale)")
                }

                OutlinedTextField(
                    value = musicPrompt,
                    onValueChange = { musicPrompt = it },
                    label = { Text("Song Theme, Mood or Suno/Udio Idea") },
                    placeholder = { Text("e.g. Upbeat Bengali-English electronic pop anthem about building AI") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.generateMediaDirectorScript("MUSIC", musicPrompt) },
                    enabled = musicPrompt.isNotBlank() && mediaDirectorState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Compose Lyrics, Chords & Style Tags")
                }
                MediaDirectorOutputView(mediaDirectorState)
            }
        }
    }
}

@Composable
private fun MediaDirectorOutputView(state: AiTaskState<String>) {
    when (state) {
        is AiTaskState.Loading -> CircularProgressIndicator()
        is AiTaskState.Streaming -> Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            FormattedMessageBody(text = state.partialText, modifier = Modifier.padding(14.dp))
        }
        is AiTaskState.Success -> Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            FormattedMessageBody(text = state.data, modifier = Modifier.padding(14.dp))
        }
        is AiTaskState.Error -> Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(14.dp)
            )
        }
        else -> Unit
    }
}

private fun saveBitmapToGallery(context: android.content.Context, bitmap: Bitmap) {
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "OmniAI_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create media file")
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        Toast.makeText(context, "Saved image to Gallery", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(context, "Failed to save image: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
