package cl.inacap.farmastock.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.ImportErrorType
import cl.inacap.farmastock.domain.model.ProductFormError
import cl.inacap.farmastock.domain.model.ReceptionError

@StringRes
fun ProductFormError.messageRes(): Int = when (this) {
    ProductFormError.SKU_REQUIRED -> R.string.err_sku_required
    ProductFormError.NAME_REQUIRED -> R.string.err_name_required
    ProductFormError.CODE_REQUIRED -> R.string.err_code_required
    ProductFormError.BARCODE_INVALID -> R.string.err_barcode_invalid
    ProductFormError.MIN_STOCK_INVALID -> R.string.err_min_stock
}

@StringRes
fun ImportErrorType.messageRes(): Int = when (this) {
    ImportErrorType.MISSING_COLUMNS -> R.string.import_err_missing_columns
    ImportErrorType.SKU_EMPTY -> R.string.import_err_sku_empty
    ImportErrorType.NAME_EMPTY -> R.string.import_err_name_empty
    ImportErrorType.TYPE_INVALID -> R.string.import_err_type
    ImportErrorType.MIN_STOCK_INVALID -> R.string.import_err_min_stock
    ImportErrorType.BARCODE_INVALID -> R.string.import_err_barcode
    ImportErrorType.CODE_CONFLICT -> R.string.import_err_code_conflict
}

@Composable
fun receptionErrorText(error: ReceptionError, detail: String? = null): String = when (error) {
    ReceptionError.NOT_AUTHENTICATED -> stringResource(R.string.err_not_authenticated)
    ReceptionError.NO_PROVIDER -> stringResource(R.string.err_provider_required)
    ReceptionError.NO_LINES -> stringResource(R.string.err_no_lines)
    ReceptionError.PRODUCT_REQUIRED -> stringResource(R.string.err_product_required)
    ReceptionError.LOT_REQUIRED -> stringResource(R.string.err_lot_required)
    ReceptionError.EXPIRY_REQUIRED -> stringResource(R.string.err_expiry_required)
    ReceptionError.EXPIRY_PAST -> stringResource(R.string.err_expiry_past)
    ReceptionError.QUANTITY_INVALID -> stringResource(R.string.err_quantity)
    ReceptionError.PRICE_INVALID -> stringResource(R.string.err_price)
    ReceptionError.PRODUCT_NOT_FOUND -> stringResource(R.string.err_product_not_found)
    ReceptionError.LOT_EXPIRY_MISMATCH -> stringResource(R.string.err_lot_mismatch, detail.orEmpty())
    ReceptionError.STORAGE_ERROR -> stringResource(R.string.err_storage)
}

@StringRes
fun cl.inacap.farmastock.domain.model.MovementReason.labelRes(): Int = when (this) {
    cl.inacap.farmastock.domain.model.MovementReason.VENTA_LIBRE -> R.string.reason_venta_libre
    cl.inacap.farmastock.domain.model.MovementReason.RECETA_SIMPLE -> R.string.reason_receta_simple
    cl.inacap.farmastock.domain.model.MovementReason.RECETA_RETENIDA -> R.string.reason_receta_retenida
    cl.inacap.farmastock.domain.model.MovementReason.RECETA_CHEQUE -> R.string.reason_receta_cheque
    cl.inacap.farmastock.domain.model.MovementReason.RETIRO_ALERTA_ISP -> R.string.reason_retiro_isp
    cl.inacap.farmastock.domain.model.MovementReason.MERMA_VENCIMIENTO -> R.string.reason_merma
    cl.inacap.farmastock.domain.model.MovementReason.DEVOLUCION_PROVEEDOR -> R.string.reason_devolucion
    cl.inacap.farmastock.domain.model.MovementReason.RECEPCION_PROVEEDOR -> R.string.reason_recepcion
    cl.inacap.farmastock.domain.model.MovementReason.CORRECCION -> R.string.reason_correccion
}

@Composable
fun exitErrorText(error: cl.inacap.farmastock.domain.model.ExitError, available: Int? = null): String = when (error) {
    cl.inacap.farmastock.domain.model.ExitError.NOT_AUTHENTICATED -> stringResource(R.string.err_not_authenticated)
    cl.inacap.farmastock.domain.model.ExitError.PRODUCT_REQUIRED -> stringResource(R.string.err_product_required)
    cl.inacap.farmastock.domain.model.ExitError.QUANTITY_INVALID -> stringResource(R.string.err_quantity)
    cl.inacap.farmastock.domain.model.ExitError.WITHDRAWER_REQUIRED -> stringResource(R.string.err_withdrawer_required)
    cl.inacap.farmastock.domain.model.ExitError.REASON_INVALID -> stringResource(R.string.err_reason_invalid)
    cl.inacap.farmastock.domain.model.ExitError.LOT_REQUIRED -> stringResource(R.string.err_lot_required_reason)
    cl.inacap.farmastock.domain.model.ExitError.LOT_NOT_FOUND -> stringResource(R.string.err_lot_not_found)
    cl.inacap.farmastock.domain.model.ExitError.EXPIRED_LOT -> stringResource(R.string.err_expired_lot)
    cl.inacap.farmastock.domain.model.ExitError.INSUFFICIENT_STOCK -> stringResource(R.string.err_insufficient, available ?: 0)
    cl.inacap.farmastock.domain.model.ExitError.STORAGE_ERROR -> stringResource(R.string.err_storage)
}
