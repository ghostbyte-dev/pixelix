//
//  SwiftTipJarProvider.swift
//  iosApp
//
//  StoreKit 2 implementation of the tip jar (consumable in-app purchases).
//

import Foundation
import StoreKit
import ComposeApp

final class SwiftTipJarProvider: NSObject, TipJarProvider {
    private var products: [String: Product] = [:]
    private var updatesTask: Task<Void, Never>?

    override init() {
        super.init()
        // Finish transactions that complete outside of a purchase() call,
        // e.g. approved "Ask to Buy" requests or interrupted purchases.
        updatesTask = Task.detached {
            for await result in Transaction.updates {
                switch result {
                case .verified(let transaction), .unverified(let transaction, _):
                    await transaction.finish()
                }
            }
        }
    }

    deinit {
        updatesTask?.cancel()
    }

    func loadProducts(productIds: [String], callback: TipJarProductsCallback) {
        Task { @MainActor in
            do {
                let loaded = try await Product.products(for: productIds)
                    .sorted { $0.price < $1.price }
                loaded.forEach { self.products[$0.id] = $0 }
                callback.onResult(
                    products: loaded.map {
                        TipJarProductInfo(
                            id: $0.id,
                            title: $0.displayName,
                            productDescription: $0.description,
                            displayPrice: $0.displayPrice
                        )
                    },
                    error: nil
                )
            } catch {
                callback.onResult(products: [], error: error.localizedDescription)
            }
        }
    }

    func purchase(productId: String, callback: TipJarPurchaseCallback) {
        Task { @MainActor in
            do {
                var product = self.products[productId]
                if product == nil {
                    product = try await Product.products(for: [productId]).first
                }
                guard let product else {
                    callback.onResult(status: TipJarPurchaseStatus.shared.FAILED, error: "Product not found")
                    return
                }

                switch try await product.purchase() {
                case .success(let verification):
                    switch verification {
                    case .verified(let transaction):
                        await transaction.finish()
                        callback.onResult(status: TipJarPurchaseStatus.shared.SUCCESS, error: nil)
                    case .unverified(let transaction, let verificationError):
                        await transaction.finish()
                        callback.onResult(
                            status: TipJarPurchaseStatus.shared.FAILED,
                            error: verificationError.localizedDescription
                        )
                    }
                case .userCancelled:
                    callback.onResult(status: TipJarPurchaseStatus.shared.CANCELLED, error: nil)
                case .pending:
                    callback.onResult(status: TipJarPurchaseStatus.shared.PENDING, error: nil)
                @unknown default:
                    callback.onResult(status: TipJarPurchaseStatus.shared.FAILED, error: nil)
                }
            } catch {
                callback.onResult(status: TipJarPurchaseStatus.shared.FAILED, error: error.localizedDescription)
            }
        }
    }
}
