package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.quotes.QuoteCatalog
import com.example.model.ShadowQuote
import com.example.ui.components.accentColor
import com.example.ui.components.copyQuoteToClipboard
import com.example.ui.components.shareQuote
import com.example.ui.theme.AtomicViolet
import com.example.ui.theme.CrimsonMoon
import java.util.Locale

@Composable
fun QuoteStageScreen(
    initialQuote: ShadowQuote,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onToggleFavorite: (ShadowQuote) -> Unit,
    onCopiedFeedback: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val pool = remember(initialQuote.category) {
        QuoteCatalog.getByCategory(initialQuote.category).ifEmpty { QuoteCatalog.allQuotes }
    }
    var currentIndex by remember(initialQuote.id) {
        mutableIntStateOf(pool.indexOfFirst { it.id == initialQuote.id }.coerceAtLeast(0))
    }
    val quote = pool[currentIndex]
    val isFavorited = quote.id in favoriteIds

    var atomicBurstCount by remember { mutableIntStateOf(0) }
    var isAtomicSurge by remember { mutableStateOf(false) }

    val scaleAnim by animateFloatAsState(
        targetValue = if (isAtomicSurge) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 320f),
        finishedListener = { isAtomicSurge = false },
        label = "atomicScale"
    )

    val infinitePulse = rememberInfiniteTransition(label = "auraPulse")
    val auraAlpha by infinitePulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraAlpha"
    )

    var isTtsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.GERMAN
                isTtsReady = true
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07060B))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_atomic_aura),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = auraAlpha
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AtomicViolet.copy(alpha = if (isAtomicSurge) 0.42f else 0.14f),
                            Color(0xCC07060B),
                            Color(0xF507060B)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        tts.stop()
                        onBack()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stage_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Zurück",
                        tint = Color.White
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "${quote.category.title} • ${currentIndex + 1}/${pool.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = { onToggleFavorite(quote) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stage_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorited) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Spruch merken",
                        tint = if (isFavorited) AtomicViolet else Color.White
                    )
                }
            }

            // Center Stage Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .scale(scaleAnim)
                        .fillMaxWidth()
                        .background(
                            color = Color(0x9912101B),
                            shape = MaterialTheme.shapes.extraLarge
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    AtomicViolet.copy(alpha = if (isAtomicSurge) 0.95f else 0.5f),
                                    CrimsonMoon.copy(alpha = if (isAtomicSurge) 0.95f else 0.4f)
                                )
                            ),
                            shape = MaterialTheme.shapes.extraLarge
                        )
                        .padding(26.dp)
                ) {
                    AnimatedContent(
                        targetState = quote to atomicBurstCount,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "stageQuoteContent"
                    ) { (displayedQuote, _) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = displayedQuote.intensity.accentColor().copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "${displayedQuote.persona.displayName.uppercase()} • ${displayedQuote.intensity.label.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = displayedQuote.intensity.accentColor(),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            Text(
                                text = "„${displayedQuote.text}“",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = "Perfekt für: ${displayedQuote.occasionTip}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFC8C2DA),
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Dramatic Atomic & TTS Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            isAtomicSurge = true
                            atomicBurstCount++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AtomicViolet,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stage_atomic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("I Am Atomic")
                    }

                    if (isTtsReady) {
                        OutlinedButton(
                            onClick = {
                                if (isSpeaking) {
                                    tts.stop()
                                    isSpeaking = false
                                } else {
                                    isSpeaking = true
                                    tts.speak(
                                        quote.text,
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        quote.id
                                    )
                                }
                            },
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("stage_tts_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSpeaking) "Stopp" else "Vorlesen",
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Bottom Navigation & Share Bar
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.09f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = {
                                tts.stop()
                                isSpeaking = false
                                currentIndex = if (currentIndex == 0) pool.lastIndex else currentIndex - 1
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Vorheriger Spruch",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.09f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = {
                                tts.stop()
                                isSpeaking = false
                                currentIndex = (pool.indices).random()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = "Zufälliger Spruch",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.09f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = {
                                tts.stop()
                                isSpeaking = false
                                currentIndex = (currentIndex + 1) % pool.size
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Nächster Spruch",
                                tint = Color.White
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            copyQuoteToClipboard(context, quote)
                            onCopiedFeedback()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Kopieren",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Button(
                        onClick = { shareQuote(context, quote) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonMoon,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Teilen")
                    }
                }
            }
        }
    }
}
