package com.daniebeler.pfpixelix

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.lang.ref.WeakReference

class AppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        FileKit.init(this)
        MyApplication.currentActivity = WeakReference(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()


        setContent {
            App(MyApplication.appComponent) { finish() }
        }
        if (savedInstanceState == null) {
            handleNewIntent(intent, this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNewIntent(intent, this)
    }

    private fun handleNewIntent(intent: Intent, appActivity: AppActivity) {
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString?.let { onExternalUrl(it) }
            }
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                val imageUris = handleSharePhotoIntent(intent, contentResolver, cacheDir, appActivity)
                if (imageUris.isNotEmpty()) {
                    imageUris.forEach { uri ->
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (e: SecurityException) {
                            e.printStackTrace() // Handle permission denial gracefully
                        }
                    }
                    onExternalFileShare(imageUris)
                }
            }
        }

        val destination = intent.getStringExtra("navigation_destination")
        val accountId = intent.getStringExtra("account_id")
        val username = intent.getStringExtra("username")
        if (destination == "profile" && accountId != null && username != null) {
            onExternalNotification(accountId, username)
        } else if (destination == "push_notification") {
            val pushNotificationIntentHandler = MyApplication.appComponent.pushNotificationIntentHandler
            pushNotificationIntentHandler.onNotificationsOpen()
        }
    }

    private fun onExternalUrl(url: String) {
        val systemUrlHandler = MyApplication.appComponent.systemUrlHandler
        systemUrlHandler.onRedirect(url)
    }

    private fun onExternalFileShare(uris: List<Uri>) {
        val systemFileShare = MyApplication.appComponent.systemFileShare
        systemFileShare.share(uris)
    }

    private fun onExternalNotification(accountId: String, username: String) {
        val accountIntentHandler = MyApplication.appComponent.accountIntentHandler
        accountIntentHandler.onAccountOpen(accountId, username)
    }
}

actual fun EdgeToEdgeDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
    usePlatformDefaultWidth: Boolean
): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = usePlatformDefaultWidth,
    decorFitsSystemWindows = false
)

private fun saveUriToCache(uri: Uri, contentResolver: ContentResolver, cacheDir: File, appActivity: AppActivity, mimeType: String): Uri? {
    try {
        var fileExtension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        if (fileExtension == null) {
            fileExtension = if (mimeType.startsWith("video/")) {
                "mp4"
            } else if (mimeType.startsWith("image/")) {
                "jpg"
            } else {
                "bin"
            }
        }
        val file = File(cacheDir, "shared_image_${System.currentTimeMillis()}.${fileExtension}")

        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }
        return FileProvider.getUriForFile(
            appActivity,
            "${appActivity.packageName}.provider",
            file
        )
    } catch (e: Throwable) {
        e.printStackTrace()
    }
    return null
}

private fun handleSharePhotoIntent(
    intent: Intent, contentResolver: ContentResolver, cacheDir: File, appActivity: AppActivity
): List<Uri> {
    val action = intent.action
    val type = intent.type
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    var imageUris: List<Uri> = emptyList()
    when {
        Intent.ACTION_SEND == action && type != null -> {
            if (type.startsWith("image/") || type.startsWith("video/")) {
                val singleUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(
                        Intent.EXTRA_STREAM, Uri::class.java
                    )
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(
                        Intent.EXTRA_STREAM
                    ) as? Uri
                }
                singleUri?.let { uri ->
                    val cachedUri = saveUriToCache(uri, contentResolver, cacheDir, appActivity, type)
                    imageUris =
                        cachedUri?.let { listOf(it) } ?: emptyList() // Wrap single image in a list
                }
            }
        }

        Intent.ACTION_SEND_MULTIPLE == action && type != null -> {
            val receivedUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(
                    Intent.EXTRA_STREAM, Uri::class.java
                )
            } else {
                @Suppress("DEPRECATION") intent.getParcelableArrayListExtra(
                    Intent.EXTRA_STREAM
                )
            }
            imageUris = receivedUris?.mapNotNull {
                saveUriToCache(
                    it, contentResolver, cacheDir, appActivity, type
                )
            } ?: emptyList()
        }
    }
    return imageUris
}