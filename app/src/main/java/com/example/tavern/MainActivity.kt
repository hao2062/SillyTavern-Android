package com.example.tavern

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var tavern: TavernWebView
    private lateinit var speech: SpeechPlayer
    private lateinit var readButton: Button
    private lateinit var brightnessButton: Button
    private lateinit var connectionError: LinearLayout
    private var dimmed = false
    private var readingReply = false
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        readButton = Button(this).apply {
            setText(R.string.read)
            setOnClickListener { toggleSpeech() }
        }
        brightnessButton = Button(this).apply {
            setOnClickListener { setDimmed(!dimmed) }
        }
        connectionError = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            val padding = (24 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
            addView(TextView(context).apply {
                gravity = Gravity.CENTER
                setText(R.string.connect_error)
            })
            addView(Button(context).apply {
                setText(R.string.retry)
                setOnClickListener { loadTavern() }
            })
        }
        tavern = TavernWebView(this, ::showLoadError, ::chooseFiles)
        speech = SpeechPlayer(this, { playing ->
            readButton.setText(if (playing) R.string.stop else R.string.read)
        }, ::showMessage)

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(tavern, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(connectionError, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(LinearLayout(context).apply {
                addView(readButton, LinearLayout.LayoutParams(0, -2, 1f))
                addView(brightnessButton, LinearLayout.LayoutParams(0, -2, 1f))
            })
        })

        setDimmed(savedInstanceState?.getBoolean("dimmed") ?: false)
        loadTavern()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("dimmed", dimmed)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_J && event.isCtrlPressed &&
            !event.isAltPressed && !event.isShiftPressed && !event.isMetaPressed
        ) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) toggleSpeech()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        fileCallback?.onReceiveValue(null)
        speech.close()
        (tavern.parent as? LinearLayout)?.removeView(tavern)
        tavern.destroy()
        super.onDestroy()
    }

    @Deprecated("Used for WebView file picker results")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != FILE_PICKER) return
        val callback = fileCallback
        fileCallback = null
        callback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
    }

    private fun loadTavern() {
        connectionError.visibility = View.GONE
        tavern.visibility = View.VISIBLE
        readButton.isEnabled = true
        tavern.openTavern()
    }

    private fun showLoadError() {
        speech.stop()
        tavern.visibility = View.GONE
        readButton.isEnabled = false
        connectionError.visibility = View.VISIBLE
    }

    private fun toggleSpeech() {
        if (speech.isPlaying) {
            speech.stop()
            return
        }
        if (!readButton.isEnabled || readingReply) return
        readingReply = true
        tavern.readLatestReply { reply ->
            readingReply = false
            if (isDestroyed || !readButton.isEnabled) return@readLatestReply
            if (reply.isNullOrBlank()) showMessage(R.string.no_reply) else speech.speak(reply)
        }
    }

    private fun setDimmed(value: Boolean) {
        dimmed = value
        window.attributes = window.attributes.apply {
            screenBrightness = if (dimmed) 0.03f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        brightnessButton.setText(if (dimmed) R.string.restore else R.string.dim)
    }

    @Suppress("DEPRECATION")
    private fun chooseFiles(
        params: WebChromeClient.FileChooserParams,
        callback: ValueCallback<Array<Uri>>,
    ): Boolean {
        fileCallback?.onReceiveValue(null)
        fileCallback = callback
        return try {
            startActivityForResult(params.createIntent(), FILE_PICKER)
            true
        } catch (_: ActivityNotFoundException) {
            fileCallback = null
            false
        }
    }

    private fun showMessage(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val FILE_PICKER = 1
    }
}
