package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.components.HSInput
import io.horizontalsystems.designkit.components.InputState
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import java.math.BigDecimal

/**
 * The shop's product list under the issue form: a tap on a product issues its order at its price,
 * with its name in the request's label (never in the memo). Products are added with a name and a
 * price and removed one by one; they are kept with the ledger.
 */
@Composable
internal fun ProductList(
    products: List<CashierProduct>,
    sellEnabled: Boolean,
    sellable: (BigDecimal) -> Boolean,
    onSell: (CashierProduct) -> Unit,
    onProduct: (ProductAction) -> Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        body_leah(stringResource(R.string.Zcash_Cashier_Products))
        caption_grey(stringResource(R.string.Zcash_Cashier_ProductsDescription))
        products.forEach { product ->
            ProductRow(product, sellEnabled && sellable(product.priceKzt), { onSell(product) }, { onProduct(ProductAction.Remove(product.name)) })
        }
        if (products.size < CashierProducts.MAX) AddProduct(onProduct)
    }
}

@Composable
private fun ProductRow(product: CashierProduct, enabled: Boolean, onSell: () -> Unit, onRemove: () -> Unit) {
    val sellLabel = stringResource(R.string.Zcash_Cashier_ProductSell)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = enabled, onClickLabel = sellLabel, role = Role.Button, onClick = onSell)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            subhead1_leah(product.name)
            subhead1_leah(formatKzt(product.priceKzt))
        }
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(R.string.Zcash_Cashier_ProductRemove),
            onClick = onRemove,
        )
    }
}

@Composable
private fun AddProduct(onProduct: (ProductAction) -> Boolean) {
    var name by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var refused by rememberSaveable { mutableStateOf(false) }
    HSInput(
        value = name,
        onValueChange = {
            name = it
            refused = false
        },
        hint = stringResource(R.string.Zcash_Cashier_ProductName),
        state = if (refused) InputState.Error else InputState.Default,
        description = if (refused) stringResource(R.string.Zcash_Cashier_ProductInvalid) else null,
        singleLine = true,
    )
    HSInput(
        value = price,
        onValueChange = {
            price = it
            refused = false
        },
        hint = stringResource(R.string.Zcash_Cashier_ProductPrice),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        trailing = { subhead1_leah(TENGE) },
    )
    HSButton(
        modifier = Modifier.fillMaxWidth(),
        variant = ButtonVariant.Secondary,
        title = stringResource(R.string.Zcash_Cashier_ProductAdd),
        enabled = name.isNotBlank() && price.isNotBlank(),
        onClick = {
            if (onProduct(ProductAction.Add(name, price))) {
                name = ""
                price = ""
            } else {
                refused = true
            }
        },
    )
}
