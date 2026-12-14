@file:androidx.annotation.OptIn(markerClass = [UnstableApi::class])

package org.fossify.gallery.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Point
import android.graphics.SurfaceTexture
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.util.DisplayMetrics
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewConfiguration
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.google.android.material.appbar.AppBarLayout
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.fadeIn
import org.fossify.commons.extensions.fadeOut
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getFilenameFromUri
import org.fossify.commons.extensions.getFormattedDuration
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.onGlobalLayout
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateBrightness
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.gallery.R
import org.fossify.gallery.databinding.ActivityVideoPlayerBinding
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.extensions.isPathHiddenOrEncrypted
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.getActionBarHeight
import org.fossify.gallery.extensions.getFormattedDuration
import org.fossify.gallery.extensions.getFriendlyMessage
import org.fossify.gallery.extensions.hideSystemUI
import org.fossify.gallery.extensions.isLargeScreen
import org.fossify.gallery.extensions.openPath
import org.fossify.gallery.extensions.shareMediumPath
import org.fossify.gallery.extensions.showSystemUI
import org.fossify.gallery.fragments.PlaybackSpeedFragment
import org.fossify.gallery.helpers.CalypsoToolbarMenuController
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.DRAG_THRESHOLD
import org.fossify.gallery.helpers.EncryptedMediaDataSource
import org.fossify.gallery.helpers.FAST_FORWARD_VIDEO_MS
import org.fossify.gallery.helpers.GO_TO_NEXT_ITEM
import org.fossify.gallery.helpers.GO_TO_PREV_ITEM
import org.fossify.gallery.helpers.HIDE_SYSTEM_UI_DELAY
import org.fossify.gallery.helpers.KeepScreenOnPolicy
import org.fossify.gallery.helpers.MAX_CLOSE_DOWN_GESTURE_DURATION
import org.fossify.gallery.helpers.MAX_ZOOM_EQUALITY_TOLERANCE
import org.fossify.gallery.helpers.ROTATE_BY_ASPECT_RATIO
import org.fossify.gallery.helpers.ROTATE_BY_DEVICE_ROTATION
import org.fossify.gallery.helpers.ROTATE_BY_SYSTEM_SETTING
import org.fossify.gallery.helpers.SHOW_NEXT_ITEM
import org.fossify.gallery.helpers.SHOW_PREV_ITEM
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.VideoGestureCallbacks
import org.fossify.gallery.helpers.VideoGestureHelper
import org.fossify.gallery.helpers.VideoPlaybackUtils
import org.fossify.gallery.helpers.VideoSpeedUiHelper
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.vault.VaultLockAwarePlayer
import org.fossify.gallery.interfaces.PlaybackSpeedListener
import kotlin.math.max
import kotlin.math.min

open class VideoPlayerActivity : BaseViewerActivity(), SeekBar.OnSeekBarChangeListener,
    TextureView.SurfaceTextureListener, PlaybackSpeedListener {
    companion object {
        private const val PLAY_WHEN_READY_DRAG_DELAY = 100L
        private const val TOUCH_SLOP_DIVIDER = 3
    }

    internal var mIsFullscreen = false
    internal var mIsPlaying = false
    private var mWasVideoStarted = false
    internal var mIsDragged = false
    private var mIsOrientationLocked = false
    private var mHasAudio = true
    private var mScreenWidth = 0
    internal var mCurrTime = 0L
    internal var mLastDisplayedSecond = -1L
    private var mSkippedToEnd = false
    private var mDuration = 0L
    private var mDragThreshold = 0f
    private var mTouchDownX = 0f
    private var mMenuController: CalypsoToolbarMenuController? = null
    private var mTouchDownY = 0f
    private var mTouchDownTime = 0L
    private var mProgressAtDown = 0L
    private var mCloseDownThreshold = 100f

    internal var mUri: Uri? = null
    internal var mExoPlayer: ExoPlayer? = null
    internal var mEncryptedDataSourceFactory: EncryptedMediaDataSource.Factory? = null
    internal var mNeedsVaultReload = false
    internal var mVaultLockListener: VaultLockAwarePlayer? = null
    private var mVideoSize = Point(0, 0)
    internal var mTimerHandler = Handler()
    internal var mPlayWhenReadyHandler = Handler()
    internal val mTimerRunnable: Runnable by lazy { createProgressTimerRunnable() }

    private var mIgnoreCloseDown = false
    private var mTouchSlop = 0
    private var mOriginalBrightness: Float? = null
    private lateinit var mPlaybackSpeedPill: TextView
    private lateinit var videoGestureHelper: VideoGestureHelper

    internal val binding by viewBinding(ActivityVideoPlayerBinding::inflate)

    override val contentHolder: View
        get() = binding.videoPlayerHolder

    override val appBarLayout: AppBarLayout
        get() = binding.videoAppbar

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        mPlaybackSpeedPill = binding.playbackSpeedPill
        mTouchSlop = (ViewConfiguration.get(this).scaledTouchSlop) / TOUCH_SLOP_DIVIDER
        videoGestureHelper = VideoGestureHelper(
            touchSlop = mTouchSlop,
            callbacks = VideoGestureCallbacks(
                isPlaying = { mIsPlaying },
                getCurrentSpeed = { config.playbackSpeed },
                setPlaybackSpeed = { speed ->
                    mExoPlayer?.setPlaybackSpeed(speed) // Set to 2x speed
                    updatePlaybackSpeed(speed)
                },
                showPill = { mPlaybackSpeedPill.fadeIn() },
                hidePill = { mPlaybackSpeedPill.fadeOut() },
                performHaptic = { contentHolder.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) },
                disallowParentIntercept = { contentHolder.parent.requestDisallowInterceptTouchEvent(true) })
        )
        setupEdgeToEdge(
            padBottomSystem = listOf(binding.bottomVideoTimeHolder.root),
        )
        setupOptionsMenu()
        setupOrientation()
        initPlayer()
    }

    override fun onResume() {
        super.onResume()
        applyScreenCapturePolicy()
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (config.blackBackground) {
            binding.videoPlayerHolder.background = ColorDrawable(Color.BLACK)
        }

        mOriginalBrightness = window.updateBrightness(config.maxBrightness, mOriginalBrightness)
        if (VaultSessionManager.isReauthPending()) {
            return
        }
        if (handleExpiredVaultInResume()) {
            return
        }
        maybeReloadEncryptedPlayerOnResume()
        mExoPlayer?.repeatMode = if (config.loopVideos) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        updateTextColors(binding.videoPlayerHolder)
    }

    override fun onPause() {
        super.onPause()
        mMenuController?.dismiss()
        pauseVideo()

        if (config.rememberLastVideoPosition && mWasVideoStarted) {
            saveVideoProgress()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            unregisterVaultPlaybackLockHook()
            pauseVideo()
            updateDisplayedCurrTime(0L, force = true)
            releaseExoPlayer()
            binding.bottomVideoTimeHolder.videoSeekbar.progress = 0
            stopProgressTimer()
            mTimerHandler.removeCallbacksAndMessages(null)
            mPlayWhenReadyHandler.removeCallbacksAndMessages(null)
        }
    }

    override fun isVaultSessionSurface(): Boolean =
        CryptoManager.isEncryptedFile((mUri ?: intent.data)?.path.orEmpty())

    override fun clearVaultSurfaceStateOnExpiry() {
        handleVaultLockedTeardown()
    }

    private fun setupOptionsMenu() {
        binding.videoToolbar.apply {
            setTitleTextColor(Color.WHITE)
            navigationIcon = resources.getColoredDrawableWithColor(
                org.fossify.commons.R.drawable.ic_arrow_left_vector,
                Color.WHITE
            )
        }

        mMenuController?.dismiss()
        mMenuController = CalypsoToolbarMenuController(
            activity = this,
            toolbar = binding.videoToolbar,
            menuRes = R.menu.menu_video_player,
            isBarAction = { item -> item.itemId == R.id.menu_share },
            anchorViewProvider = { binding.videoToolbar },
            alignRightInsetDpProvider = { 12f },
            barIconColorProvider = { Color.WHITE },
            onItemSelected = { itemId ->
                when (itemId) {
                    R.id.menu_force_portrait -> toggleOrientation(SCREEN_ORIENTATION_PORTRAIT)
                    R.id.menu_force_landscape -> toggleOrientation(SCREEN_ORIENTATION_LANDSCAPE)
                    R.id.menu_force_landscape_reverse -> toggleOrientation(SCREEN_ORIENTATION_REVERSE_LANDSCAPE)
                    R.id.menu_default_orientation -> toggleOrientation(SCREEN_ORIENTATION_UNSPECIFIED)
                    R.id.menu_open_with -> openPath(mUri!!.toString(), true)
                    R.id.menu_share -> shareMediumPath(mUri!!.toString())
                    else -> return@CalypsoToolbarMenuController false
                }
                true
            }
        ).apply {
            // Android 16 ignores force-orientation requests on large screens (sw >= 600dp).
            if (isLargeScreen) {
                menu.findItem(R.id.menu_change_orientation)?.isVisible = false
            }
            syncToolbar()
        }

        binding.videoToolbar.setNavigationOnClickListener {
            finish()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        setVideoSize()
        initTimeHolder()
        binding.videoSurfaceFrame.onGlobalLayout {
            binding.videoSurfaceFrame.controller.resetState()
        }
    }

    private fun setupOrientation() {
        if (!mIsOrientationLocked) {
            if (config.screenRotation == ROTATE_BY_DEVICE_ROTATION) {
                requestedOrientation = SCREEN_ORIENTATION_SENSOR
            } else if (config.screenRotation == ROTATE_BY_SYSTEM_SETTING) {
                requestedOrientation = SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    private fun initPlayer() {
        mUri = intent.data ?: return
        val rawPath = mUri?.path ?: ""
        binding.videoToolbar.title = if (CryptoManager.isEncryptedFile(rawPath)) {
            CryptoManager.readMetadata(java.io.File(rawPath))?.originalName ?: getFilenameFromUri(mUri!!)
        } else {
            getFilenameFromUri(mUri!!)
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // Calculate the top margin using the safe inset value
            val pillTopMargin = systemBars.top + resources.getActionBarHeight(this) +
                resources.getDimension(org.fossify.commons.R.dimen.normal_margin).toInt()

            // Apply the margin to the pill
            (mPlaybackSpeedPill.layoutParams as? RelativeLayout.LayoutParams)?.apply {
                setMargins(0, pillTopMargin, 0, 0)
            }

            // Return the insets so other views can consume them if needed
            insets
        }
        initTimeHolder()

        showSystemUI()
        window.decorView.setOnSystemUiVisibilityChangeListener { visibility ->
            val isFullscreen = visibility and View.SYSTEM_UI_FLAG_FULLSCREEN != 0
            fullscreenToggled(isFullscreen)
        }

        binding.bottomVideoTimeHolder.videoCurrTime.setOnClickListener { doSkip(false) }
        binding.bottomVideoTimeHolder.videoDuration.setOnClickListener { doSkip(true) }
        binding.bottomVideoTimeHolder.videoTogglePlayPause.setOnClickListener { togglePlayPause() }
        binding.bottomVideoTimeHolder.videoPlaybackSpeed.setOnClickListener { showPlaybackSpeedPicker() }
        binding.bottomVideoTimeHolder.videoToggleMute.setOnClickListener {
            config.muteVideos = !config.muteVideos
            updatePlayerMuteState(showToast = true)
        }

        binding.videoSurfaceFrame.setOnClickListener { toggleFullscreen() }
        binding.videoSurfaceFrame.controller.settings.swallowDoubleTaps = true

        binding.bottomVideoTimeHolder.videoNextFile.beVisibleIf(
            intent.getBooleanExtra(
                SHOW_NEXT_ITEM,
                false
            )
        )
        binding.bottomVideoTimeHolder.videoNextFile.setOnClickListener { handleNextFile() }

        binding.bottomVideoTimeHolder.videoPrevFile.beVisibleIf(
            intent.getBooleanExtra(
                SHOW_PREV_ITEM,
                false
            )
        )
        binding.bottomVideoTimeHolder.videoPrevFile.setOnClickListener { handlePrevFile() }

        val gestureDetector =
            GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDoubleTap(e: MotionEvent): Boolean {
                    handleDoubleTap(e.rawX)
                    return true
                }
            })

        binding.videoSurfaceFrame.setOnTouchListener { view, event ->
            videoGestureHelper.onTouchEvent(event)

            if (videoGestureHelper.isLongPressActive) {
                return@setOnTouchListener true
            }

            handleEvent(event)
            gestureDetector.onTouchEvent(event)
            false
        }

        initExoPlayer()
        binding.videoSurface.surfaceTextureListener = this

        if (config.allowVideoGestures) {
            binding.videoBrightnessController.initialize(
                this,
                binding.slideInfo,
                true,
                binding.videoPlayerHolder,
                singleTap = { x, y ->
                    toggleFullscreen()
                },
                doubleTap = { x, y ->
                    doSkip(false)
                })

            binding.videoVolumeController.initialize(
                this,
                binding.slideInfo,
                false,
                binding.videoPlayerHolder,
                singleTap = { x, y ->
                    toggleFullscreen()
                },
                doubleTap = { x, y ->
                    doSkip(true)
                })
        } else {
            binding.videoBrightnessController.beGone()
            binding.videoVolumeController.beGone()
        }

        if (config.hideSystemUI) {
            Handler().postDelayed({
                fullscreenToggled(true)
            }, HIDE_SYSTEM_UI_DELAY)
        }

        mDragThreshold = DRAG_THRESHOLD * resources.displayMetrics.density
    }

    internal fun initExoPlayer() {
        val uri = mUri ?: return
        val rawPath = uri.path ?: ""
        val cachePath = if (uri.scheme == null || uri.scheme == "file") {
            rawPath
        } else {
            uri.toString()
        }
        val (mediaSource, isEncrypted) = createPlayerMediaSource(uri, rawPath, cachePath)
        val loadControl = buildStandaloneVideoLoadControl(isEncrypted)

        mExoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(applicationContext))
            // EXACT keeps skips and seek-bar moves accurate. CLOSEST_SYNC snaps to the nearest
            // keyframe, which made a 10 s skip advance only e.g. 8 s.
            .setSeekParameters(SeekParameters.EXACT)
            .setLoadControl(loadControl)
            .build()
            .apply {
                setPlaybackSpeed(config.playbackSpeed)
                setMediaSource(mediaSource, mCurrTime.coerceAtLeast(0L))
                setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(), false
                )
                if (config.loopVideos) {
                    repeatMode = Player.REPEAT_MODE_ONE
                }
                prepare()
                initListeners()
            }

        registerVaultPlaybackLockHook(isEncrypted)
        updatePlayerMuteState()
    }

    private fun ExoPlayer.initListeners() {
        addListener(object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                @Player.DiscontinuityReason reason: Int
            ) {
                // Reset progress views when video loops.
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    binding.bottomVideoTimeHolder.videoSeekbar.progress = 0
                    binding.bottomVideoTimeHolder.videoCurrTime.text = 0.getFormattedDuration()
                }
            }

            override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> videoPrepared()
                    Player.STATE_ENDED -> videoCompleted()
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                mVideoSize.x = videoSize.width
                mVideoSize.y = videoSize.height
                setVideoSize()
            }

            override fun onPlayerErrorChanged(error: PlaybackException?) {
                binding.errorMessageHolder.errorMessage.apply {
                    if (error != null) {
                        text = error.getFriendlyMessage(context)
                        setTextColor(if (context.config.blackBackground) Color.WHITE else context.getProperTextColor())
                        fadeIn()
                    } else {
                        beGone()
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                super.onTracksChanged(tracks)
                mHasAudio = tracks.containsType(C.TRACK_TYPE_AUDIO)
                updatePlayerMuteState()
            }
        })
    }

    private fun videoPrepared() {
        if (!mWasVideoStarted) {
            binding.bottomVideoTimeHolder.videoTogglePlayPause.beVisible()
            binding.bottomVideoTimeHolder.videoPlaybackSpeed.beVisible()
            binding.bottomVideoTimeHolder.videoToggleMute.beVisible()
            mDuration = VideoPlaybackUtils.sanitizeDurationMs(mExoPlayer!!.duration)
            binding.bottomVideoTimeHolder.videoSeekbar.max = VideoPlaybackUtils.toSeekBarMax(mDuration)
            binding.bottomVideoTimeHolder.videoDuration.text = mDuration.getFormattedDuration()
            if (mCurrTime > 0L) {
                setPosition(mCurrTime)
            }
            updatePlaybackSpeed(config.playbackSpeed)

            if (config.rememberLastVideoPosition) {
                setLastVideoSavedPosition()
            }

            if (config.autoplayVideos) {
                resumeVideo()
            } else {
                binding.bottomVideoTimeHolder.videoTogglePlayPause.setImageResource(org.fossify.commons.R.drawable.ic_play_outline_vector)
            }
        }
    }

    private fun handleDoubleTap(x: Float) {
        val instantWidth = mScreenWidth / 7
        when {
            x <= instantWidth -> doSkip(false)
            x >= mScreenWidth - instantWidth -> doSkip(true)
            else -> togglePlayPause()
        }
    }

    override fun shouldKeepScreenOnForContent(): Boolean {
        return KeepScreenOnPolicy.shouldKeepViewerScreenOn(
            isActivityResumed = isViewerResumed,
            isForegroundOperationActive = ForegroundOperationRegistry.isActive,
            isSlideshowActive = false,
            keepScreenOnSetting = config.keepScreenOn,
            isCurrentItemVideo = true,
            isCurrentVideoActive = mIsPlaying,
        )
    }

    private fun resumeVideo() {
        binding.bottomVideoTimeHolder.videoTogglePlayPause.setImageResource(org.fossify.commons.R.drawable.ic_pause_outline_vector)
        if (mExoPlayer == null) {
            return
        }

        val wasEnded = didVideoEnd()
        if (wasEnded) {
            setPosition(0)
        }

        mWasVideoStarted = true
        mIsPlaying = true
        mExoPlayer?.playWhenReady = true
        startProgressTimer()
        syncKeepScreenOn()
    }

    private fun pauseVideo() {
        stopProgressTimer()
        binding.bottomVideoTimeHolder.videoTogglePlayPause.setImageResource(org.fossify.commons.R.drawable.ic_play_outline_vector)
        val player = mExoPlayer ?: return

        mIsPlaying = false
        mCurrTime = player.currentPosition.coerceAtLeast(0L)
        if (!didVideoEnd()) {
            player.playWhenReady = false
        }

        syncKeepScreenOn()
    }

    private fun togglePlayPause() {
        mIsPlaying = !mIsPlaying
        if (mIsPlaying) {
            resumeVideo()
        } else {
            pauseVideo()
        }
    }

    private fun updatePlayerMuteState(showToast: Boolean = false) {
        val isMuted = config.muteVideos
        if (mHasAudio) {
            if (isMuted) mExoPlayer?.mute() else mExoPlayer?.unmute()
        } else if (showToast && mWasVideoStarted) {
            toast(R.string.video_no_sound)
        }

        val drawableId = when {
            !mHasAudio -> R.drawable.ic_vector_no_sound
            isMuted -> R.drawable.ic_vector_speaker_off
            else -> R.drawable.ic_vector_speaker_on
        }

        binding.bottomVideoTimeHolder.videoToggleMute.setImageResource(drawableId)
    }

    private fun setPosition(milliseconds: Long) {
        val safeMs = milliseconds.coerceAtLeast(0L)
        mSkippedToEnd = false
        mCurrTime = safeMs
        mExoPlayer?.seekTo(safeMs)
        val seekbar = binding.bottomVideoTimeHolder.videoSeekbar
        seekbar.progress = VideoPlaybackUtils.toSeekBarProgress(safeMs, seekbar.max)
        updateDisplayedCurrTime(safeMs, force = true)
    }

    private fun setLastVideoSavedPosition() {
        val seconds = config.getLastVideoPosition(mUri.toString())
        if (seconds > 0) {
            setPosition(seconds * 1000L)
        }
    }

    private fun videoCompleted() {
        val player = mExoPlayer ?: return

        clearLastVideoSavedProgress()
        val completedDuration = VideoPlaybackUtils.effectiveDurationMs(
            player.duration,
            maxOf(mDuration, player.currentPosition.coerceAtLeast(0L)),
        )
        if (completedDuration > 0L && mDuration <= 0L) {
            mDuration = completedDuration
            binding.bottomVideoTimeHolder.videoSeekbar.max = VideoPlaybackUtils.toSeekBarMax(mDuration)
            binding.bottomVideoTimeHolder.videoDuration.text = mDuration.getFormattedDuration()
        }
        mCurrTime = completedDuration
        binding.bottomVideoTimeHolder.videoSeekbar.progress =
            binding.bottomVideoTimeHolder.videoSeekbar.max
        updateDisplayedCurrTime(completedDuration, force = true)
        pauseVideo()
    }

    private fun didVideoEnd(): Boolean {
        val player = mExoPlayer
        val currentPos = player?.currentPosition ?: 0L
        val duration = VideoPlaybackUtils.effectiveDurationMs(player?.duration ?: C.TIME_UNSET, mDuration)
        return VideoPlaybackUtils.isVideoEnded(
            skippedToEnd = mSkippedToEnd,
            playbackState = player?.playbackState,
            currentPosMs = currentPos,
            durationMs = duration,
        )
    }

    private fun saveVideoProgress() {
        if (!didVideoEnd()) {
            config.saveLastVideoPosition(
                mUri.toString(),
                mExoPlayer!!.currentPosition.toInt() / 1000
            )
        }
    }

    private fun clearLastVideoSavedProgress() {
        config.removeLastVideoPosition(mUri.toString())
    }

    private fun setVideoSize() {
        val videoProportion = mVideoSize.x.toFloat() / mVideoSize.y.toFloat()
        val display = windowManager.defaultDisplay
        val screenWidth: Int
        val screenHeight: Int

        val realMetrics = DisplayMetrics()
        display.getRealMetrics(realMetrics)
        screenWidth = realMetrics.widthPixels
        screenHeight = realMetrics.heightPixels

        val screenProportion = screenWidth.toFloat() / screenHeight.toFloat()

        binding.videoSurface.layoutParams.apply {
            if (videoProportion > screenProportion) {
                width = screenWidth
                height = (screenWidth.toFloat() / videoProportion).toInt()
            } else {
                width = (videoProportion * screenHeight.toFloat()).toInt()
                height = screenHeight
            }
            binding.videoSurface.layoutParams = this
        }

        val multiplier = if (screenWidth > screenHeight) 0.5 else 0.8
        mScreenWidth = (screenWidth * multiplier).toInt()

        if (config.screenRotation == ROTATE_BY_ASPECT_RATIO) {
            if (mVideoSize.x > mVideoSize.y) {
                requestedOrientation = SCREEN_ORIENTATION_LANDSCAPE
            } else if (mVideoSize.x < mVideoSize.y) {
                requestedOrientation = SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    private fun toggleOrientation(orientation: Int) {
        mIsOrientationLocked = orientation != SCREEN_ORIENTATION_UNSPECIFIED
        requestedOrientation = orientation
    }

    private fun toggleFullscreen() {
        if (!videoGestureHelper.wasLongPressHandled()) {
            fullscreenToggled(!mIsFullscreen)
        } else {
            videoGestureHelper.updateLongPressHandled()
        }
    }

    private fun fullscreenToggled(isFullScreen: Boolean) {
        mIsFullscreen = isFullScreen
        if (isFullScreen) {
            stopProgressTimer()
            hideSystemUI()
        } else {
            showSystemUI()
            syncVisibleProgressUi(forceText = true)
            startProgressTimer()
        }

        val newAlpha = if (isFullScreen) 0f else 1f
        arrayOf(
            binding.bottomVideoTimeHolder.videoPrevFile,
            binding.bottomVideoTimeHolder.videoTogglePlayPause,
            binding.bottomVideoTimeHolder.videoNextFile,
            binding.bottomVideoTimeHolder.videoPlaybackSpeed,
            binding.bottomVideoTimeHolder.videoToggleMute,
            binding.bottomVideoTimeHolder.videoCurrTime,
            binding.bottomVideoTimeHolder.videoSeekbar,
            binding.bottomVideoTimeHolder.videoDuration,
            binding.topShadow,
            binding.videoBottomGradient
        ).forEach {
            it.animate().alpha(newAlpha).start()
        }
        binding.bottomVideoTimeHolder.videoSeekbar.setOnSeekBarChangeListener(if (mIsFullscreen) null else this)
        arrayOf(
            binding.bottomVideoTimeHolder.videoPrevFile,
            binding.bottomVideoTimeHolder.videoNextFile,
            binding.bottomVideoTimeHolder.videoPlaybackSpeed,
            binding.bottomVideoTimeHolder.videoToggleMute,
            binding.bottomVideoTimeHolder.videoCurrTime,
            binding.bottomVideoTimeHolder.videoDuration,
        ).forEach {
            it.isClickable = !mIsFullscreen
        }

        binding.videoAppbar.animate().alpha(newAlpha).withStartAction {
            binding.videoAppbar.beVisible()
        }.withEndAction {
            binding.videoAppbar.beVisibleIf(newAlpha == 1f)
        }.start()
    }

    private fun showPlaybackSpeedPicker() {
        val fragment = PlaybackSpeedFragment()
        fragment.show(supportFragmentManager, PlaybackSpeedFragment::class.java.simpleName)
        fragment.setListener(this)
    }

    override fun updatePlaybackSpeed(speed: Float) {
        VideoSpeedUiHelper.updateSpeedButton(binding.bottomVideoTimeHolder.videoPlaybackSpeed, speed)
        mExoPlayer?.setPlaybackSpeed(speed)
    }

    private fun initTimeHolder() {
        val safeDuration = VideoPlaybackUtils.sanitizeDurationMs(mDuration)
        binding.bottomVideoTimeHolder.videoSeekbar.setOnSeekBarChangeListener(this)
        binding.bottomVideoTimeHolder.videoSeekbar.max = VideoPlaybackUtils.toSeekBarMax(safeDuration)
        binding.bottomVideoTimeHolder.videoDuration.text = safeDuration.getFormattedDuration()
        updateDisplayedCurrTime(mCurrTime, force = true)
        applyProperHorizontalInsets(binding.bottomVideoTimeHolder.videoTimeHolder)
        startProgressTimer()
    }

    private fun doSkip(forward: Boolean) {
        val player = mExoPlayer ?: return

        val curr = player.currentPosition.coerceAtLeast(0L)
        val duration = VideoPlaybackUtils.effectiveDurationMs(player.duration, mDuration)
        val skipMs = config.videoDoubleTapFastForward * 1000L
        val isLooping = config.loopVideos || player.repeatMode == Player.REPEAT_MODE_ONE

        val skipResult = VideoPlaybackUtils.computeSkipResult(
            currentPosMs = curr,
            skipMs = skipMs,
            durationMs = duration,
            forward = forward,
        )

        if (skipResult.reachedEnd) {
            if (isLooping) {
                player.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(false))
                setPosition(0L)
            } else {
                // ExoPlayer clamps a seek-to-end to the last frame and keeps playing, so drive the
                // completed state ourselves: pause, show the play icon, and treat it as ended so
                // pressing play restarts from 0.
                player.playWhenReady = false
                mSkippedToEnd = true
                videoCompleted()
            }
            return
        }

        player.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(false))
        setPosition(skipResult.targetPositionMs)
    }

    private fun handleEvent(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                mTouchDownX = event.rawX
                mTouchDownY = event.rawY
                mTouchDownTime = System.currentTimeMillis()
                mProgressAtDown = mExoPlayer!!.currentPosition
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                mIgnoreCloseDown = true
            }
            MotionEvent.ACTION_MOVE -> {
                val diffX = event.rawX - mTouchDownX
                val diffY = event.rawY - mTouchDownY

                if (mIsDragged || (Math.abs(diffX) > mDragThreshold && Math.abs(diffX) > Math.abs(
                        diffY
                    )) && binding.videoSurfaceFrame.controller.state.zoom == 1f
                ) {
                    if (!mIsDragged) {
                        mExoPlayer?.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(true))
                        arrayOf(
                            binding.bottomVideoTimeHolder.videoCurrTime,
                            binding.bottomVideoTimeHolder.videoSeekbar,
                            binding.bottomVideoTimeHolder.videoDuration,
                        ).forEach {
                            it.animate().alpha(1f).start()
                        }
                    }
                    mIgnoreCloseDown = true
                    mIsDragged = true
                    var percent = ((diffX / mScreenWidth) * 100).toInt()
                    percent = min(100, max(-100, percent))

                    val effectiveDuration = VideoPlaybackUtils.effectiveDurationMs(
                        mExoPlayer?.duration ?: C.TIME_UNSET,
                        mDuration,
                    )
                    if (effectiveDuration > 0L) {
                        val skipLength = effectiveDuration * (percent.toDouble() / 100)
                        var newProgress = mProgressAtDown + skipLength
                        newProgress = newProgress.coerceIn(0.0, effectiveDuration.toDouble())
                        setPosition(newProgress.toLong())
                        resetPlayWhenReady()
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val diffX = mTouchDownX - event.rawX
                val diffY = mTouchDownY - event.rawY

                val downGestureDuration = System.currentTimeMillis() - mTouchDownTime
                val isSwipeDown = Math.abs(diffY) > Math.abs(diffX) && diffY < -mCloseDownThreshold
                val isUnzoomed =
                    kotlin.math.abs(binding.videoSurfaceFrame.controller.state.zoom - 1f) < MAX_ZOOM_EQUALITY_TOLERANCE
                val isValidCloseSwipe =
                    isSwipeDown && downGestureDuration < MAX_CLOSE_DOWN_GESTURE_DURATION && isUnzoomed
                val canCloseDown = event.actionMasked == MotionEvent.ACTION_UP &&
                    config.allowDownGesture &&
                    !mIgnoreCloseDown
                if (canCloseDown && isValidCloseSwipe) {
                    supportFinishAfterTransition()
                }

                mIgnoreCloseDown = false
                if (mIsDragged) {
                    mExoPlayer?.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(false))
                    setPosition(mCurrTime)
                    if (mIsFullscreen) {
                        arrayOf(
                            binding.bottomVideoTimeHolder.videoCurrTime,
                            binding.bottomVideoTimeHolder.videoSeekbar,
                            binding.bottomVideoTimeHolder.videoDuration,
                        ).forEach {
                            it.animate().alpha(0f).start()
                        }
                    }

                    if (!mIsPlaying) {
                        mPlayWhenReadyHandler.removeCallbacksAndMessages(null)
                    }
                }
                mIsDragged = false
            }
        }
    }

    private fun handleNextFile() {
        Intent().apply {
            putExtra(GO_TO_NEXT_ITEM, true)
            setResult(RESULT_OK, this)
        }
        finish()
    }

    private fun handlePrevFile() {
        Intent().apply {
            putExtra(GO_TO_PREV_ITEM, true)
            setResult(RESULT_OK, this)
        }
        finish()
    }

    private fun resetPlayWhenReady() {
        mExoPlayer?.playWhenReady = false
        mPlayWhenReadyHandler.removeCallbacksAndMessages(null)
        mPlayWhenReadyHandler.postDelayed({
            if (mIsPlaying) {
                mExoPlayer?.playWhenReady = true
            }
        }, PLAY_WHEN_READY_DRAG_DELAY)
    }

    internal fun updatePlayPauseIconForLockedTeardown() {
        binding.bottomVideoTimeHolder.videoTogglePlayPause.setImageResource(
            org.fossify.commons.R.drawable.ic_play_outline_vector
        )
    }

    internal fun releaseExoPlayer() {
        mExoPlayer?.apply {
            setVideoSurface(null)
            stop()
            clearMediaItems()
            release()
        }
        mExoPlayer = null
        mEncryptedDataSourceFactory?.release()
        mEncryptedDataSourceFactory = null
    }

    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
        if (mExoPlayer != null && fromUser) {
            mExoPlayer?.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(mIsDragged))
            setPosition(progress.toLong())
            resetPlayWhenReady()
        }
    }

    override fun onStartTrackingTouch(seekBar: SeekBar?) {
        mIsDragged = true
        mExoPlayer?.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(true))
    }

    override fun onStopTrackingTouch(seekBar: SeekBar?) {
        val wasDragged = mIsDragged
        mIsDragged = false
        val player = mExoPlayer ?: return

        mPlayWhenReadyHandler.removeCallbacksAndMessages(null)
        player.setSeekParameters(VideoPlaybackUtils.seekParametersForScrubState(false))
        if (wasDragged && seekBar != null) {
            setPosition(seekBar.progress.toLong())
        }

        if (mIsPlaying) {
            player.playWhenReady = true
        }
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture) = false

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        mExoPlayer?.setVideoSurface(Surface(binding.videoSurface.surfaceTexture))
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
}
