package com.daniebeler.pfpixelix

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeUIViewController
import coil3.SingletonImageLoader
import com.daniebeler.pfpixelix.di.AppComponent
import com.daniebeler.pfpixelix.domain.service.icon.IosAppIconManager
import com.daniebeler.pfpixelix.utils.KmpContext
import com.daniebeler.pfpixelix.domain.service.tipjar.TipJarServiceHolder
import com.daniebeler.pfpixelix.utils.IosTipJarService
import com.daniebeler.pfpixelix.utils.PushNotificationHandlerHolder
import com.daniebeler.pfpixelix.utils.TipJarProviderHolder
import com.daniebeler.pfpixelix.utils.configureLogger
import dev.zacsweers.metro.createGraphFactory
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi

class IosUrlCallback {
    var onRedirect: (String) -> Unit = {}
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class,
    ExperimentalNativeApi::class
)
fun AppViewController(urlCallback: IosUrlCallback): UIViewController {
    var viewController: UIViewController? = null
    val appComponent = createGraphFactory<AppComponent.Factory>().create(
        object : KmpContext() {
            override val viewController get() = viewController!!
        },
        IosAppIconManager()
    )

    configureLogger()

    TipJarProviderHolder.provider?.let {
        TipJarServiceHolder.service = IosTipJarService(it)
    }

    SingletonImageLoader.setSafe {
        appComponent.provideImageLoader()
    }

    urlCallback.onRedirect = {
        appComponent.systemUrlHandler.onRedirect(it)
    }

    PushNotificationHandlerHolder.onNotificationTapped = { accountId ->
        appComponent.pushNotificationIntentHandler.onNotificationsOpen(accountId)
    }
    PushNotificationHandlerHolder.onNotificationReceived = {
        appComponent.pushNotificationIntentHandler.onPushActivity()
    }

    val finishApp = {}
    viewController = ComposeUIViewController(
        configure = {
            parallelRendering = true
        }
    ) {
        App(appComponent) {
            finishApp()
        }
    }

    return viewController
}