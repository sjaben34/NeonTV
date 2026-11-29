package com.neontv.app

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.ui.PlayerView

@UnstableApi
class PlayerActivity : ComponentActivity() {
    companion object { var playlist: List<Channel> = emptyList() }

    private lateinit var player: ExoPlayer
    private lateinit var view: PlayerView
    private var index = 0
    private var retries = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        index = intent.getIntExtra("index", 0)

        // Buffer generoso para evitar travamentos em streams ao vivo
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 2_500, 5_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        // Descodificação por hardware com fallback automático para outro descodificador
        val renderers = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        val dataSource = OkHttpDataSource.Factory(M3uParser.http).setUserAgent("NeonTV/1.0")
        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(dataSource)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(6))

        val trackSelector = DefaultTrackSelector(this).apply {
            setParameters(buildUponParameters().setExceedRendererCapabilitiesIfNecessary(true))
        }

        player = ExoPlayer.Builder(this, renderers)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setVideoScalingMode(C.VIDEO_SCALING_MODE_SCALE_TO_FIT)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Live a cair atrás da janela: volta ao ponto ao vivo
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    player.seekToDefaultPosition(); player.prepare(); return
                }
                if (retries++ < 5) {
                    view.postDelayed({ player.prepare(); player.play() }, 1500L * retries)
                } else Toast.makeText(this@PlayerActivity, "Canal indisponível", Toast.LENGTH_SHORT).show()
            }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_READY) retries = 0 }
        })

        view = PlayerView(this).apply {
            player = this@PlayerActivity.player
            keepScreenOn = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        setContentView(view)
        play(index)
    }

    private fun play(i: Int) {
        if (playlist.isEmpty()) { finish(); return }
        index = (i + playlist.size) % playlist.size
        retries = 0
        val ch = playlist[index]
        player.setMediaItem(MediaItem.Builder().setUri(ch.url)
            .setLiveConfiguration(MediaItem.LiveConfiguration.Builder().setTargetOffsetMs(8_000).build())
            .build())
        player.prepare(); player.playWhenReady = true
        Toast.makeText(this, ch.name, Toast.LENGTH_SHORT).show()
    }

    // Comando de TV: cima/baixo e CH+/CH- mudam de canal
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_DPAD_UP -> { play(index - 1); true }
        KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_DPAD_DOWN -> { play(index + 1); true }
        else -> super.onKeyDown(keyCode, event)
    }

    override fun onStop() { super.onStop(); player.pause() }
    override fun onStart() { super.onStart(); if (::player.isInitialized) player.play() }
    override fun onDestroy() { super.onDestroy(); player.release() }
}
