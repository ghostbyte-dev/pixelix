//
//  SwiftWebPushKeyProvider.swift
//  iosApp
//
//  Created by Daniel Hiebeler on 17.10.26.
//

import Foundation
import CryptoKit
import Security

struct WebPushKeys {
    let subscriptionId: String
    let privateKey: P256.KeyAgreement.PrivateKey
    let auth: Data   // 16 bytes
}

struct DecryptedPushContent {
    let title: String?
    let body: String?
    let badgeCount: Int?
}

enum WebPushKeyStore {
    static let service = "webpush"
    static let accessGroup: String? = nil

    static func apnsEnvironment() -> String {
        if let provisionURL = Bundle.main.url(forResource: "embedded", withExtension: "mobileprovision"),
           let provisionData = try? Data(contentsOf: provisionURL),
           let provisionString = String(data: provisionData, encoding: .ascii),
           let keyRange = provisionString.range(of: "<key>aps-environment</key>") {
            let suffix = provisionString[keyRange.upperBound...]
            if let start = suffix.range(of: "<string>"),
               let end = suffix.range(of: "</string>", range: start.upperBound..<suffix.endIndex) {
                let value = String(suffix[start.upperBound..<end.lowerBound])
                    .trimmingCharacters(in: .whitespacesAndNewlines)
                if value == "production" {
                    return "production"
                } else if value == "development" {
                    return "sandbox"
                }
            }
        }
        #if DEBUG
        return "sandbox"
        #else
        return "production"
        #endif
    }

    private static func baseQuery() -> [String: Any] {
        var q: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
        ]
        if let g = accessGroup { q[kSecAttrAccessGroup as String] = g }
        return q
    }

    private static func accountQuery(_ account: String) -> [String: Any] {
        var q = baseQuery()
        q[kSecAttrAccount as String] = account
        return q
    }

    private static func parseKeyItem(_ dict: [String: Any]) -> WebPushKeys? {
        guard let blob = dict[kSecValueData as String] as? Data,
              blob.count == 48,
              let key = try? P256.KeyAgreement.PrivateKey(rawRepresentation: Data(blob.prefix(32)))
        else { return nil }

        let subscriptionId: String
        if let genericData = dict[kSecAttrGeneric as String] as? Data,
           let id = String(data: genericData, encoding: .utf8),
           !id.isEmpty {
            subscriptionId = id
        } else {
            subscriptionId = ""
        }
        return WebPushKeys(
            subscriptionId: subscriptionId,
            privateKey: key,
            auth: Data(blob.suffix(16))
        )
    }

    // Stored blob layout: 32 bytes raw private key + 16 bytes auth, kSecAttrGeneric = subscriptionId UTF-8
    static func read(account: String) -> WebPushKeys? {
        var q = accountQuery(account)
        q[kSecReturnData as String] = true
        q[kSecReturnAttributes as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: CFTypeRef?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess,
              let dict = out as? [String: Any],
              let parsed = parseKeyItem(dict)
        else { return nil }

        if parsed.subscriptionId.isEmpty {
            let newId = UUID().uuidString.lowercased()
            let updateAttrs: [String: Any] = [
                kSecAttrGeneric as String: Data(newId.utf8)
            ]
            SecItemUpdate(accountQuery(account) as CFDictionary, updateAttrs as CFDictionary)
            return WebPushKeys(
                subscriptionId: newId,
                privateKey: parsed.privateKey,
                auth: parsed.auth
            )
        }
        return parsed
    }

    static func read(subscriptionId: String) -> WebPushKeys? {
        guard !subscriptionId.isEmpty else { return nil }
        var q = baseQuery()
        q[kSecAttrGeneric as String] = Data(subscriptionId.utf8)
        q[kSecReturnData as String] = true
        q[kSecReturnAttributes as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: CFTypeRef?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess,
              let dict = out as? [String: Any]
        else { return nil }
        return parseKeyItem(dict)
    }

    static func readAll() -> [WebPushKeys] {
        var q = baseQuery()
        q[kSecReturnData as String] = true
        q[kSecReturnAttributes as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitAll
        var out: CFTypeRef?
        let status = SecItemCopyMatching(q as CFDictionary, &out)
        guard status == errSecSuccess, let out = out else { return [] }

        if let dicts = out as? [[String: Any]] {
            return dicts.compactMap(parseKeyItem)
        } else if let dict = out as? [String: Any], let item = parseKeyItem(dict) {
            return [item]
        }
        return []
    }

    static func loadOrCreate(account: String) -> WebPushKeys? {
        if let existing = read(account: account) { return existing }

        let key = P256.KeyAgreement.PrivateKey()
        var auth = Data(count: 16)
        let status = auth.withUnsafeMutableBytes {
            SecRandomCopyBytes(kSecRandomDefault, 16, $0.baseAddress!)
        }
        guard status == errSecSuccess else { return nil }

        let subscriptionId = UUID().uuidString.lowercased()
        var q = accountQuery(account)
        q[kSecValueData as String] = key.rawRepresentation + auth
        q[kSecAttrGeneric as String] = Data(subscriptionId.utf8)
        // Lets the NSE read it while the device is locked
        q[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlock
        guard SecItemAdd(q as CFDictionary, nil) == errSecSuccess else { return nil }
        return WebPushKeys(subscriptionId: subscriptionId, privateKey: key, auth: auth)
    }

    static func delete(account: String) {
        SecItemDelete(accountQuery(account) as CFDictionary)
    }
}

enum WebPushDecryptor {
    static func decrypt(
        encryptedData: Data,
        keys: WebPushKeys,
        externalSalt: Data? = nil,
        externalSenderPubKey: Data? = nil,
        encoding: String? = nil
    ) -> Data? {
        // Attempt RFC 8188 / RFC 8291 header mode first when applicable
        if encoding != "aesgcm",
           encryptedData.count > 86 + 16,
           Int(encryptedData[20]) == 65 {
            let salt = encryptedData.subdata(in: 0..<16)
            let idlen = Int(encryptedData[20])
            let headerLength = 21 + idlen
            let senderPubKeyData = encryptedData.subdata(in: 21..<86)
            let ciphertextAndTag = encryptedData.subdata(in: headerLength..<encryptedData.count)
            if let decrypted = decryptWithParams(
                ciphertextAndTag: ciphertextAndTag,
                salt: salt,
                senderPubKeyData: senderPubKeyData,
                keys: keys
            ) {
                return decrypted
            }
        }

        // Fallback / explicit external salt + sender public key mode (s & k fields)
        if let extSalt = externalSalt, let extKey = externalSenderPubKey {
            if let decrypted = decryptWithParams(
                ciphertextAndTag: encryptedData,
                salt: extSalt,
                senderPubKeyData: extKey,
                keys: keys
            ) {
                return decrypted
            }
        }

        print("PUSH DECRYPT: All decryption attempts failed for subscription \(keys.subscriptionId).")
        return nil
    }

    private static func decryptWithParams(
        ciphertextAndTag: Data,
        salt: Data,
        senderPubKeyData: Data,
        keys: WebPushKeys
    ) -> Data? {
        guard ciphertextAndTag.count > 16 else { return nil }
        guard let senderPublicKey = try? P256.KeyAgreement.PublicKey(x963Representation: senderPubKeyData) else {
            print("PUSH DECRYPT: Failed to parse sender public key (\(senderPubKeyData.count) bytes).")
            return nil
        }
        guard let sharedSecret = try? keys.privateKey.sharedSecretFromKeyAgreement(with: senderPublicKey) else {
            print("PUSH DECRYPT: Failed ECDH shared secret calculation.")
            return nil
        }

        let ikmEcdh = sharedSecret.withUnsafeBytes { Data($0) }
        let ciphertext = ciphertextAndTag.prefix(ciphertextAndTag.count - 16)
        let tag = ciphertextAndTag.suffix(16)

        // Attempt 1: RFC 8291 / RFC 8188 (aes128gcm)
        var info = Data("WebPush: info".utf8)
        info.append(0x00)
        info.append(keys.privateKey.publicKey.x963Representation)
        info.append(senderPublicKey.x963Representation)

        let ikmKey = HKDF<SHA256>.deriveKey(
            inputKeyMaterial: SymmetricKey(data: ikmEcdh),
            salt: keys.auth,
            info: info,
            outputByteCount: 32
        )

        var cekInfo = Data("Content-Encoding: aes128gcm".utf8)
        cekInfo.append(0x00)
        let cekKey = HKDF<SHA256>.deriveKey(
            inputKeyMaterial: ikmKey,
            salt: salt,
            info: cekInfo,
            outputByteCount: 16
        )

        var nonceInfo = Data("Content-Encoding: nonce".utf8)
        nonceInfo.append(0x00)
        let nonceKey = HKDF<SHA256>.deriveKey(
            inputKeyMaterial: ikmKey,
            salt: salt,
            info: nonceInfo,
            outputByteCount: 12
        )
        let nonceData = nonceKey.withUnsafeBytes { Data($0) }

        if let nonce = try? AES.GCM.Nonce(data: nonceData),
           let sealedBox = try? AES.GCM.SealedBox(nonce: nonce, ciphertext: ciphertext, tag: tag),
           let decryptedRecord = try? AES.GCM.open(sealedBox, using: cekKey) {
            print("PUSH DECRYPT: Successfully decrypted using aes128gcm (RFC 8188).")
            return removeECEPadding(from: decryptedRecord)
        }

        // Attempt 2: Draft-04 (aesgcm)
        var context = Data("P-256".utf8)
        context.append(0x00)
        context.append(contentsOf: [0x00, 0x41])
        context.append(keys.privateKey.publicKey.x963Representation)
        context.append(contentsOf: [0x00, 0x41])
        context.append(senderPublicKey.x963Representation)

        var authInfo = Data("Content-Encoding: auth".utf8)
        authInfo.append(0x00)
        let ikmDraftKey = HKDF<SHA256>.deriveKey(
            inputKeyMaterial: SymmetricKey(data: ikmEcdh),
            salt: keys.auth,
            info: authInfo,
            outputByteCount: 32
        )

        var draftCekInfo = Data("Content-Encoding: aesgcm".utf8)
        draftCekInfo.append(0x00)
        draftCekInfo.append(context)
        let draftCekKey = HKDF<SHA256>.deriveKey(
            inputKeyMaterial: ikmDraftKey,
            salt: salt,
            info: draftCekInfo,
            outputByteCount: 16
        )

        var draftNonceInfo = Data("Content-Encoding: nonce".utf8)
        draftNonceInfo.append(0x00)
        draftNonceInfo.append(context)
        let draftNonceKey = HKDF<SHA256>.deriveKey(
            inputKeyMaterial: ikmDraftKey,
            salt: salt,
            info: draftNonceInfo,
            outputByteCount: 12
        )
        let draftNonceData = draftNonceKey.withUnsafeBytes { Data($0) }

        if let nonce = try? AES.GCM.Nonce(data: draftNonceData),
           let sealedBox = try? AES.GCM.SealedBox(nonce: nonce, ciphertext: ciphertext, tag: tag),
           let decryptedRecord = try? AES.GCM.open(sealedBox, using: draftCekKey) {
            print("PUSH DECRYPT: Successfully decrypted using aesgcm (Draft-04).")
            if decryptedRecord.count >= 2 {
                let padLen = Int(decryptedRecord[0]) << 8 | Int(decryptedRecord[1])
                if decryptedRecord.count >= 2 + padLen {
                    return decryptedRecord.subdata(in: (2 + padLen)..<decryptedRecord.count)
                }
            }
            return decryptedRecord
        }

        return nil
    }

    private static func removeECEPadding(from data: Data) -> Data {
        guard let lastNonZeroIndex = data.lastIndex(where: { $0 != 0 }) else {
            return data
        }
        let delimiter = data[lastNonZeroIndex]
        if delimiter == 0x02 || delimiter == 0x01 {
            return Data(data[data.startIndex..<lastNonZeroIndex])
        }
        return data
    }
}

enum WebPushNotificationHandler {
    private static func decodeBase64OrBase64URL(_ string: String) -> Data? {
        var base64 = string
            .replacingOccurrences(of: "-", with: "+")
            .replacingOccurrences(of: "_", with: "/")
        let padLen = (4 - (base64.count % 4)) % 4
        if padLen > 0 {
            base64.append(contentsOf: String(repeating: "=", count: padLen))
        }
        return Data(base64Encoded: base64)
    }

    private static func parseBadgeCount(from dict: [String: Any]?) -> Int? {
        guard let dict = dict, let raw = dict["badgeCount"] else { return nil }
        if let intVal = raw as? Int { return intVal }
        if let numVal = raw as? NSNumber { return numVal.intValue }
        if let strVal = raw as? String { return Int(strVal) }
        return nil
    }

    static func parseDecryptedJSON(from data: Data) -> DecryptedPushContent? {
        guard let jsonObject = try? JSONSerialization.jsonObject(with: data, options: []) as? [String: Any] else {
            return nil
        }

        var extractedTitle: String?
        var extractedBody: String?
        var extractedBadge: Int?

        if let notificationDict = jsonObject["notification"] as? [String: Any] {
            extractedTitle = notificationDict["title"] as? String
            if let payloadDict = notificationDict["payload"] as? [String: Any] {
                extractedBody = payloadDict["m"] as? String ?? notificationDict["body"] as? String
            } else {
                extractedBody = notificationDict["body"] as? String
            }
            extractedBadge = parseBadgeCount(from: notificationDict["data"] as? [String: Any])
        } else if let payloadDict = jsonObject["payload"] as? [String: Any] {
            extractedBody = payloadDict["m"] as? String
            extractedTitle = jsonObject["title"] as? String
            extractedBadge = parseBadgeCount(from: jsonObject["data"] as? [String: Any])
        } else if let aps = jsonObject["aps"] as? [String: Any] {
            if let alert = aps["alert"] as? [String: Any] {
                extractedTitle = alert["title"] as? String
                extractedBody = alert["body"] as? String
            }
            extractedBadge = (aps["badge"] as? NSNumber)?.intValue
        } else {
            extractedTitle = jsonObject["title"] as? String
            extractedBody = jsonObject["body"] as? String
            extractedBadge = parseBadgeCount(from: jsonObject["data"] as? [String: Any])
                ?? parseBadgeCount(from: jsonObject)
        }

        if let b = extractedBody, b == "apns-default-message" {
            extractedBody = nil
        }

        if extractedTitle != nil || extractedBody != nil || extractedBadge != nil {
            return DecryptedPushContent(
                title: extractedTitle,
                body: extractedBody,
                badgeCount: extractedBadge
            )
        }
        return nil
    }

    static func decryptAndParse(userInfo: [AnyHashable: Any]) -> DecryptedPushContent? {
        let externalSaltStr = (userInfo["s"] as? String) ?? (userInfo["salt"] as? String)
        let externalSalt = externalSaltStr.flatMap(decodeBase64OrBase64URL)

        var externalPubKeyStr = (userInfo["k"] as? String)
            ?? (userInfo["crypto-key"] as? String)
            ?? (userInfo["dh"] as? String)
        if let str = externalPubKeyStr, str.contains("dh=") {
            externalPubKeyStr = str.components(separatedBy: "dh=").last?.components(separatedBy: ";").first
        }
        let externalPubKey = externalPubKeyStr.flatMap(decodeBase64OrBase64URL)
        let encoding = userInfo["e"] as? String
        let subscriptionId = userInfo["i"] as? String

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
                // 1. Direct JSON check (unencrypted)
                if let parsed = parseDecryptedJSON(from: data),
                   parsed.title != nil || parsed.body != nil {
                    return parsed
                }

                // 2. Build ordered candidate key list: matching subscriptionId first, then all stored keys
                var candidates: [WebPushKeys] = []
                if let subId = subscriptionId, let matched = WebPushKeyStore.read(subscriptionId: subId) {
                    candidates.append(matched)
                }
                for keys in WebPushKeyStore.readAll() {
                    if let subId = subscriptionId, !subId.isEmpty, keys.subscriptionId == subId {
                        continue
                    }
                    candidates.append(keys)
                }

                for keys in candidates {
                    if let decryptedData = WebPushDecryptor.decrypt(
                        encryptedData: data,
                        keys: keys,
                        externalSalt: externalSalt,
                        externalSenderPubKey: externalPubKey,
                        encoding: encoding
                    ),
                       let parsed = parseDecryptedJSON(from: decryptedData) {
                        return parsed
                    }
                }
            }
        }

        // 3. Fallback: direct dictionary payload
        if let data = try? JSONSerialization.data(withJSONObject: userInfo, options: []),
           let parsed = parseDecryptedJSON(from: data),
           parsed.title != nil || parsed.body != nil {
            return parsed
        }

        return nil
    }
}

extension Data {
    func base64URLNoPadding() -> String {
        base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }
}
