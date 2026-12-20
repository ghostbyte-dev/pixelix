import UserNotifications

final class NotificationService: UNNotificationServiceExtension {
    private var contentHandler: ((UNNotificationContent) -> Void)?
    private var bestAttemptContent: UNMutableNotificationContent?

    override func didReceive(
        _ request: UNNotificationRequest,
        withContentHandler contentHandler: @escaping (UNNotificationContent) -> Void
    ) {
        self.contentHandler = contentHandler
        let attempt = (request.content.mutableCopy() as? UNMutableNotificationContent)
            ?? UNMutableNotificationContent()
        self.bestAttemptContent = attempt

        if let decrypted = WebPushNotificationHandler.decryptAndParse(userInfo: request.content.userInfo) {
            if let title = decrypted.title, !title.isEmpty {
                attempt.title = title
            }
            if let body = decrypted.body, !body.isEmpty {
                attempt.body = body
            }
            if let badgeCount = decrypted.badgeCount {
                attempt.badge = NSNumber(value: badgeCount)
            }
            if let accountId = decrypted.accountId {
                var info = attempt.userInfo
                info["account_id"] = accountId
                attempt.userInfo = info
            }
        }

        contentHandler(attempt)
    }

    override func serviceExtensionTimeWillExpire() {
        if let contentHandler = contentHandler, let bestAttemptContent = bestAttemptContent {
            contentHandler(bestAttemptContent)
        }
    }
}
