package cl.inacap.farmastock.data.local.mapper

import cl.inacap.farmastock.data.local.dao.LotWithProduct
import cl.inacap.farmastock.data.local.dao.MovementRow
import cl.inacap.farmastock.data.local.dao.ProductStockRow
import cl.inacap.farmastock.data.local.entity.LotEntity
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.entity.ProductEntity
import cl.inacap.farmastock.data.local.entity.ProviderEntity
import cl.inacap.farmastock.data.local.entity.UserEntity
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.model.Movement
import cl.inacap.farmastock.domain.model.MovementDetail
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.model.Provider
import cl.inacap.farmastock.domain.model.User

fun UserEntity.toDomain() = User(id = id, name = name, email = email, role = role, active = active)
fun User.toEntity() = UserEntity(id = id, name = name, email = email, role = role, active = active)

fun ProviderEntity.toDomain() = Provider(id = id, name = name)

fun ProductEntity.toDomain() = Product(
    id = id, sku = sku, barcode = barcode, internalCode = internalCode, name = name,
    description = description, type = type, minStock = minStock, active = active
)

fun ProductStockRow.toDomain() = ProductWithStock(product.toDomain(), totalStock)

fun ProductDraft.toNewEntity() = ProductEntity(
    sku = sku, barcode = barcode, internalCode = internalCode, name = name,
    description = description, type = type, minStock = minStock
)

fun LotEntity.toDomain() = Lot(
    id = id, productId = productId, lotNumber = lotNumber,
    expiryDate = expiryDate, unitPrice = unitPrice, stock = stock
)

fun LotWithProduct.toDomain() = LotInfo(lot.toDomain(), product.toDomain())

fun MovementEntity.toDomain() = Movement(
    id = id, clientUuid = clientUuid, lotId = lotId, type = type, reason = reason,
    quantity = quantity, timestamp = timestamp, registeredById = registeredById,
    withdrawnById = withdrawnById, receptionId = receptionId, notes = notes, syncStatus = syncStatus
)

fun MovementRow.toDomain() = MovementDetail(movement.toDomain(), registeredByName, withdrawnByName)

fun cl.inacap.farmastock.data.local.dao.PendingMovementRow.toDomain() = cl.inacap.farmastock.domain.model.PendingMovement(
    uuid = movement.clientUuid, type = movement.type, reason = movement.reason, quantity = movement.quantity,
    timestamp = movement.timestamp, registeredById = movement.registeredById, withdrawnById = movement.withdrawnById,
    notes = movement.notes, correctsUuid = movement.correctsUuid,
    sku = sku, productName = productName, productType = productType, barcode = barcode, internalCode = internalCode,
    minStock = minStock, lotNumber = lotNumber, expiryDate = expiryDate, unitPrice = unitPrice,
    providerName = providerName, documentNumber = documentNumber
)

fun cl.inacap.farmastock.data.local.dao.FailedMovementRow.toDomain() = cl.inacap.farmastock.domain.model.FailedMovement(
    uuid = movement.clientUuid, type = movement.type, reason = movement.reason, quantity = movement.quantity,
    timestamp = movement.timestamp, productName = productName, lotNumber = lotNumber, error = movement.syncError
)
