import UIKit
import UserNotifications
import ComposeApp

@main
class AppDelegate: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    var window: UIWindow?
    let urlCallback = IosUrlCallback()

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        WebPushKeyProviderHolder.shared.provider = SwiftWebPushKeyProvider()
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        let hex = deviceToken.map { String(format: "%02x", $0) }.joined()
        ApnsTokenHolder.shared.onToken(hex: hex)
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        print("PUSH Failed to register for remote notifications: \(error)")
    }

    func application(
        _ application: UIApplication,
        configurationForConnecting connectingSceneSession: UISceneSession,
        options: UIScene.ConnectionOptions
    ) -> UISceneConfiguration {
        let config = UISceneConfiguration(
            name: "Default Configuration",
            sessionRole: connectingSceneSession.role
        )
        config.delegateClass = SceneDelegate.self
        return config
    }

    private func scheduleFallbackLocalNotification(
        from decrypted: DecryptedPushContent,
        originalUserInfo: [AnyHashable: Any]
    ) {
        let content = UNMutableNotificationContent()
        content.title = decrypted.title ?? "Pixelix"
        if let body = decrypted.body {
            content.body = body
        }
        if let badgeCount = decrypted.badgeCount {
            content.badge = NSNumber(value: badgeCount)
        }
        content.sound = .default

        var mutableUserInfo = originalUserInfo
        mutableUserInfo.removeValue(forKey: "aps")
        mutableUserInfo.removeValue(forKey: "alert")
        mutableUserInfo["isDecryptedLocal"] = true
        content.userInfo = mutableUserInfo

        let request = UNNotificationRequest(identifier: UUID().uuidString, content: content, trigger: nil)
        UNUserNotificationCenter.current().add(request) { error in
            if let error = error {
                print("PUSH Error adding local notification: \(error)")
            }
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        let userInfo = notification.request.content.userInfo

        if userInfo["isDecryptedLocal"] as? Bool == true {
            completionHandler([.banner, .list, .sound, .badge])
            return
        }

        PushNotificationHandlerHolder.shared.notifyReceived()

        // If the Notification Service Extension did not run (e.g. missing mutable-content),
        // fall back to decrypting in the app and posting a local notification.
        let currentBody = notification.request.content.body
        let needsFallbackDecrypt = userInfo["m"] != nil && (currentBody.isEmpty || currentBody == "apns-default-message")
        if needsFallbackDecrypt,
           let decrypted = WebPushNotificationHandler.decryptAndParse(userInfo: userInfo),
           let body = decrypted.body, !body.isEmpty {
            scheduleFallbackLocalNotification(from: decrypted, originalUserInfo: userInfo)
            completionHandler([])
            return
        }

        completionHandler([.banner, .list, .sound, .badge])
    }

    // User tapped the notification
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        PushNotificationHandlerHolder.shared.notifyTapped()
        completionHandler()
    }

    // Silent / background pushes
    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        if userInfo["isDecryptedLocal"] as? Bool == true {
            completionHandler(.noData)
            return
        }

        PushNotificationHandlerHolder.shared.notifyReceived()

        let aps = userInfo["aps"] as? [String: Any]
        let mutableContent = (aps?["mutable-content"] as? Int == 1) || (aps?["mutable-content"] as? Bool == true)
        let alertBody = (aps?["alert"] as? [String: Any])?["body"] as? String
        let hasValidAlert = alertBody != nil && alertBody != "apns-default-message"

        if !mutableContent && !hasValidAlert && userInfo["m"] != nil,
           let decrypted = WebPushNotificationHandler.decryptAndParse(userInfo: userInfo),
           let body = decrypted.body, !body.isEmpty {
            scheduleFallbackLocalNotification(from: decrypted, originalUserInfo: userInfo)
        }

        completionHandler(.newData)
    }
}
