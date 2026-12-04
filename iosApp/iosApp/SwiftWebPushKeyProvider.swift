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
    let privateKey: P256.KeyAgreement.PrivateKey
    let auth: Data   // 16 bytes
}

enum WebPushKeyStore {
    static let service = "webpush"
    static let accessGroup: String? = nil   // "<TeamID>.your.shared.group" once the NSE exists

    private static func query(_ account: String) -> [String: Any] {
        var q: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
        ]
        if let g = accessGroup { q[kSecAttrAccessGroup as String] = g }
        return q
    }

    // Stored blob layout: 32 bytes raw private key + 16 bytes auth
    static func read(account: String) -> WebPushKeys? {
        var q = query(account)
        q[kSecReturnData as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: CFTypeRef?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess,
              let blob = out as? Data, blob.count == 48,
              let key = try? P256.KeyAgreement.PrivateKey(rawRepresentation: Data(blob.prefix(32)))
        else { return nil }
        return WebPushKeys(privateKey: key, auth: Data(blob.suffix(16)))
    }

    static func readAll() -> [WebPushKeys] {
        var q: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitAll
        ]
        if let g = accessGroup { q[kSecAttrAccessGroup as String] = g }
        var out: CFTypeRef?
        let status = SecItemCopyMatching(q as CFDictionary, &out)
        guard status == errSecSuccess, let out = out else { return [] }

        let blobs: [Data]
        if let array = out as? [Data] {
            blobs = array
        } else if let single = out as? Data {
            blobs = [single]
        } else {
            blobs = []
        }

        return blobs.compactMap { blob in
            guard blob.count == 48,
                  let key = try? P256.KeyAgreement.PrivateKey(rawRepresentation: Data(blob.prefix(32)))
            else { return nil }
            return WebPushKeys(privateKey: key, auth: Data(blob.suffix(16)))
        }
    }

    static func loadOrCreate(account: String) -> WebPushKeys? {
        if let existing = read(account: account) { return existing }

        let key = P256.KeyAgreement.PrivateKey()
        var auth = Data(count: 16)
        let status = auth.withUnsafeMutableBytes {
            SecRandomCopyBytes(kSecRandomDefault, 16, $0.baseAddress!)
        }
        guard status == errSecSuccess else { return nil }

        var q = query(account)
        q[kSecValueData as String] = key.rawRepresentation + auth
        // Lets the NSE read it while the device is locked
        q[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlock
        guard SecItemAdd(q as CFDictionary, nil) == errSecSuccess else { return nil }
        return WebPushKeys(privateKey: key, auth: auth)
    }

    static func delete(account: String) {
        SecItemDelete(query(account) as CFDictionary)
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
        let salt: Data
        let senderPubKeyData: Data
        let ciphertextAndTag: Data

        if encryptedData.count >= 86 && Int(encryptedData[20]) == 65 {
            // Mode 1: Standard RFC 8188 header inside payload
            salt = encryptedData.subdata(in: 0..<16)
            let idlen = Int(encryptedData[20])
            let headerLength = 21 + idlen
            senderPubKeyData = encryptedData.subdata(in: 21..<86)
            ciphertextAndTag = encryptedData.subdata(in: headerLength..<encryptedData.count)
        } else if let extSalt = externalSalt, let extKey = externalSenderPubKey {
            // Mode 2: External salt and sender public key provided via userInfo headers
            salt = extSalt
            senderPubKeyData = extKey
            ciphertextAndTag = encryptedData
        } else {
            print("PUSH DECRYPT: Payload too short (\(encryptedData.count) bytes) and no external salt/key provided.")
            return nil
        }

        guard let senderPublicKey = try? P256.KeyAgreement.PublicKey(x963Representation: senderPubKeyData) else {
            print("PUSH DECRYPT: Failed to parse sender public key (\(senderPubKeyData.count) bytes).")
            return nil
        }

        guard let sharedSecret = try? keys.privateKey.sharedSecretFromKeyAgreement(with: senderPublicKey) else {
            print("PUSH DECRYPT: Failed ECDH shared secret calculation.")
            return nil
        }
        let ikmEcdh = sharedSecret.withUnsafeBytes { Data($0) }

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

        if ciphertextAndTag.count > 16 {
            let ciphertext = ciphertextAndTag.prefix(ciphertextAndTag.count - 16)
            let tag = ciphertextAndTag.suffix(16)

            if let nonce = try? AES.GCM.Nonce(data: nonceData),
               let sealedBox = try? AES.GCM.SealedBox(nonce: nonce, ciphertext: ciphertext, tag: tag),
               let decryptedRecord = try? AES.GCM.open(sealedBox, using: cekKey) {
                print("PUSH DECRYPT: Successfully decrypted using aes128gcm (RFC 8188).")
                return removeECEPadding(from: decryptedRecord)
            }
        }

        // Attempt 2: Draft-04 (aesgcm)
        var context = Data([0x00, 0x00, 0x41])
        context.append(keys.privateKey.publicKey.x963Representation)
        context.append(Data([0x00, 0x41]))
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

        if ciphertextAndTag.count > 16 {
            let ciphertext = ciphertextAndTag.prefix(ciphertextAndTag.count - 16)
            let tag = ciphertextAndTag.suffix(16)

            if let nonce = try? AES.GCM.Nonce(data: draftNonceData),
               let sealedBox = try? AES.GCM.SealedBox(nonce: nonce, ciphertext: ciphertext, tag: tag),
               let decryptedRecord = try? AES.GCM.open(sealedBox, using: draftCekKey) {
                print("PUSH DECRYPT: Successfully decrypted using aesgcm (Draft-04).")
                if decryptedRecord.count > 2 {
                    let padLen = Int(decryptedRecord[0]) << 8 | Int(decryptedRecord[1])
                    if decryptedRecord.count >= 2 + padLen {
                        return decryptedRecord.subdata(in: (2 + padLen)..<decryptedRecord.count)
                    }
                }
                return decryptedRecord
            }
        }

        print("PUSH DECRYPT: All decryption attempts failed for current key pair.")
        return nil
    }

    private static func removeECEPadding(from data: Data) -> Data {
        guard let lastNonZeroIndex = data.lastIndex(where: { $0 != 0 }) else {
            return data
        }
        let delimiter = data[lastNonZeroIndex]
        if delimiter == 0x02 || delimiter == 0x01 {
            return data.prefix(upTo: lastNonZeroIndex)
        }
        return data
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
