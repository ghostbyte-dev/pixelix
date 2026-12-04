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

    struct PushPayload: Codable {
        struct NotificationDto: Codable {
            let title: String?
            let body: String?
            let icon: String?
            struct PayloadDto: Codable {
                let m: String?
            }
            let payload: PayloadDto?
        }
        let notification: NotificationDto?
        let title: String?
        let body: String?
    }

    private func decodeBase64OrBase64URL(_ string: String) -> Data? {
        var base64 = string
            .replacingOccurrences(of: "-", with: "+")
            .replacingOccurrences(of: "_", with: "/")
        let padLen = (4 - (base64.count % 4)) % 4
        if padLen > 0 {
            base64.append(contentsOf: String(repeating: "=", count: padLen))
        }
        return Data(base64Encoded: base64)
    }

    private func parsePushPayload(from data: Data) -> (title: String?, body: String?)? {
        if let payload = try? JSONDecoder().decode(PushPayload.self, from: data) {
            let title = payload.notification?.title ?? payload.title
            let body = payload.notification?.payload?.m ?? payload.notification?.body ?? payload.body
            if let b = body, b == "apns-default-message" {
                // Ignore fallback dummy APNs message
            } else if title != nil || body != nil {
                return (title, body)
            }
        }

        if let jsonObject = try? JSONSerialization.jsonObject(with: data, options: []) as? [String: Any] {
            var extractedTitle: String?
            var extractedBody: String?

            if let notificationDict = jsonObject["notification"] as? [String: Any] {
                extractedTitle = notificationDict["title"] as? String
                if let payloadDict = notificationDict["payload"] as? [String: Any] {
                    extractedBody = payloadDict["m"] as? String ?? notificationDict["body"] as? String
                } else {
                    extractedBody = notificationDict["body"] as? String
                }
            } else if let payloadDict = jsonObject["payload"] as? [String: Any] {
                extractedBody = payloadDict["m"] as? String
                extractedTitle = jsonObject["title"] as? String
            } else if let aps = jsonObject["aps"] as? [String: Any],
                      let alert = aps["alert"] as? [String: Any] {
                extractedTitle = alert["title"] as? String
                extractedBody = alert["body"] as? String
            } else {
                extractedTitle = jsonObject["title"] as? String
                extractedBody = jsonObject["body"] as? String
            }

            if let b = extractedBody, b == "apns-default-message" {
                extractedBody = nil
            }

            if extractedTitle != nil || extractedBody != nil {
                return (extractedTitle, extractedBody)
            }
        }

        return nil
    }

    private func extractNotificationContent(from userInfo: [AnyHashable: Any]) -> (title: String?, body: String?) {
        print("PUSH extractNotificationContent userInfo keys: \(userInfo.keys)")

        let externalSaltStr = (userInfo["salt"] as? String) ?? (userInfo["s"] as? String)
        let externalSalt = externalSaltStr.flatMap(decodeBase64OrBase64URL)

        var externalPubKeyStr = (userInfo["crypto-key"] as? String) ?? (userInfo["dh"] as? String) ?? (userInfo["k"] as? String)
        if let str = externalPubKeyStr, str.contains("dh=") {
            externalPubKeyStr = str.components(separatedBy: "dh=").last?.components(separatedBy: ";").first
        }
        let externalPubKey = externalPubKeyStr.flatMap(decodeBase64OrBase64URL)

        // 1. Handle payload in key "m" (message) and "e" (encoding, e.g. aes128gcm)
        if let messageObj = userInfo["m"] {
            let mData: Data?
            if let data = messageObj as? Data {
                mData = data
            } else if let str = messageObj as? String {
                mData = decodeBase64OrBase64URL(str) ?? str.data(using: .utf8)
            } else {
                mData = nil
            }

            if let data = mData {
                print("PUSH 'm' payload length: \(data.count) bytes")

                // 1a. Direct JSON check (if message is unencrypted JSON)
                if let parsed = parsePushPayload(from: data),
                   let title = parsed.title, let body = parsed.body, !body.isEmpty, body != "apns-default-message" {
                    print("PUSH 'm' was unencrypted JSON: title=\(title), body=\(body)")
                    return (title, body)
                }

                // 1b. WebPush ECE decryption using stored keys
                let keysList = WebPushKeyStore.readAll()
                print("PUSH WebPushKeyStore returned \(keysList.count) keypair(s)")
                for (index, keys) in keysList.enumerated() {
                    if let decryptedData = WebPushDecryptor.decrypt(
                        encryptedData: data,
                        keys: keys,
                        externalSalt: externalSalt,
                        externalSenderPubKey: externalPubKey,
                        encoding: userInfo["e"] as? String
                    ) {
                        if let decryptedStr = String(data: decryptedData, encoding: .utf8) {
                            print("PUSH Decrypted string (key \(index)): \(decryptedStr)")
                        }
                        if let parsed = parsePushPayload(from: decryptedData) {
                            let title = parsed.title ?? "Pixelix"
                            if let body = parsed.body, !body.isEmpty, body != "apns-default-message" {
                                print("PUSH Successfully extracted decrypted content: title=\(title), body=\(body)")
                                return (title, body)
                            }
                        }
                    }
                }
            }
        }

        // 2. Fallback: Parse direct dictionary payload or unencrypted JSON structure (excluding dummy "apns-default-message")
        if let data = try? JSONSerialization.data(withJSONObject: userInfo, options: []),
           let parsed = parsePushPayload(from: data),
           let title = parsed.title, let body = parsed.body, !body.isEmpty, body != "apns-default-message" {
            print("PUSH Extracted fallback content: title=\(title), body=\(body)")
            return (title, body)
        }

        print("PUSH Could not extract valid non-fallback title and body.")
        return (nil, nil)
    }

    private func printUserInfoDebug(from userInfo: [AnyHashable: Any], tag: String) {
        print("PUSH \(tag): \(userInfo)")
        if let data = try? JSONSerialization.data(withJSONObject: userInfo, options: [.prettyPrinted]),
           let jsonString = String(data: data, encoding: .utf8) {
            print("PUSH \(tag) JSON:\n\(jsonString)")
        } else {
            print("PUSH \(tag) raw dict: \(userInfo)")
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        printUserInfoDebug(from: notification.request.content.userInfo, tag: "willPresent")

        if notification.request.content.userInfo["isDecryptedLocal"] as? Bool == true {
            completionHandler([.banner, .sound, .badge])
            return
        }

        let (title, body) = extractNotificationContent(from: notification.request.content.userInfo)
        if let title = title, let body = body {
            let content = UNMutableNotificationContent()
            content.title = title
            content.body = body
            content.sound = .default
            var mutableUserInfo = notification.request.content.userInfo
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
            completionHandler([])
            return
        }

        completionHandler([.banner, .sound, .badge])
    }

    // User tapped the notification
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        printUserInfoDebug(from: response.notification.request.content.userInfo, tag: "tapped")
        PushNotificationHandlerHolder.shared.onNotificationTapped()
        completionHandler()
    }

    // Silent / background pushes (and some foreground ones)
    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        printUserInfoDebug(from: userInfo, tag: "didReceiveRemoteNotification")

        if userInfo["isDecryptedLocal"] as? Bool == true {
            completionHandler(.noData)
            return
        }

        let (title, body) = extractNotificationContent(from: userInfo)
        if let title = title, let body = body {
            let content = UNMutableNotificationContent()
            content.title = title
            content.body = body
            content.sound = .default
            var mutableUserInfo = userInfo
            mutableUserInfo.removeValue(forKey: "aps")
            mutableUserInfo["isDecryptedLocal"] = true
            content.userInfo = mutableUserInfo

            let request = UNNotificationRequest(identifier: UUID().uuidString, content: content, trigger: nil)
            UNUserNotificationCenter.current().add(request) { error in
                if let error = error {
                    print("PUSH Error adding background local notification: \(error)")
                }
            }
        }

        completionHandler(.newData)
    }
}
