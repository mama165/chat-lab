package com.example.fetchy.prototype

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * The tilt prototypes, kept apart from the app: their own screen, opened from Paramètres.
 * Nothing here reads or changes the library; the photos are samples shipped with the app.
 */
class PrototypeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var view by rememberSaveable { mutableStateOf(ProtoView.HOME) }
            // The photos kept on the tray make the album; until then the album takes every moment.
            val kept = remember { mutableStateListOf<String>() }
            BackHandler { if (view == ProtoView.HOME) finish() else view = ProtoView.HOME }
            Box(Modifier.fillMaxSize().background(Proto.background).systemBarsPadding()) {
                AnimatedContent(
                    targetState = view,
                    transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f)) togetherWith fadeOut(tween(160)) },
                    label = "prototype",
                ) { current ->
                    val back = { view = ProtoView.HOME }
                    when (current) {
                        ProtoView.HOME -> PrototypeHome(kept = kept.size, onOpen = { view = it }, onClose = { finish() })
                        ProtoView.DIAL -> TimeDial(onBack = back)
                        ProtoView.FLIP -> PhotoBack(onBack = back)
                        ProtoView.TRAY -> TiltTray(
                            onBack = back,
                            onDone = { chosen ->
                                kept.clear()
                                kept.addAll(chosen)
                                view = ProtoView.ALBUM
                            },
                        )
                        ProtoView.ALBUM -> TiltAlbum(chosen = kept.toList(), onBack = back)
                        ProtoView.HOLO -> HoloCard(onBack = back)
                    }
                }
            }
        }
    }
}

enum class ProtoView { HOME, DIAL, FLIP, TRAY, ALBUM, HOLO }
