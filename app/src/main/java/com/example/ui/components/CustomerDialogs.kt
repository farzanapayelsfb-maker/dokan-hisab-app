package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CustomerEntity
import com.example.ui.DialogActionError
import com.example.util.BengaliFormat

@Composable
private fun DialogActionError.toLocalizedMessage(): String {
    return when (this) {
        DialogActionError.NameRequired -> stringResource(R.string.error_name_required)
        DialogActionError.PhoneRequired -> stringResource(R.string.error_phone_required)
        DialogActionError.PhoneInvalid -> stringResource(R.string.error_phone_invalid)
        DialogActionError.AmountInvalid -> stringResource(R.string.error_amount_invalid)
        DialogActionError.AmountPositive -> stringResource(R.string.error_amount_positive)
        DialogActionError.AmountTooLarge -> stringResource(R.string.error_amount_too_large)
        DialogActionError.NegativeDue -> stringResource(R.string.error_negative_due)
        is DialogActionError.PaymentExceedsDue -> stringResource(
            R.string.error_payment_exceeds_due,
            BengaliFormat.formatTaka(currentDuePaisa),
        )
        DialogActionError.GenericError -> stringResource(R.string.error_generic_save)
    }
}

@Composable
fun CustomerFormDialog(
    initialCustomer: CustomerEntity?,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        phone: String,
        dueText: String,
        onValidationError: (DialogActionError?, DialogActionError?, DialogActionError?) -> Unit,
    ) -> Unit,
) {
    val isEditMode = initialCustomer != null
    var name by rememberSaveable(initialCustomer?.id) {
        mutableStateOf(initialCustomer?.name.orEmpty())
    }
    var phone by rememberSaveable(initialCustomer?.id) {
        mutableStateOf(initialCustomer?.phone.orEmpty())
    }
    var dueText by rememberSaveable(initialCustomer?.id) {
        mutableStateOf(
            if (initialCustomer != null && initialCustomer.dueAmountPaisa > 0L) {
                BengaliFormat.formatPaisaForEdit(initialCustomer.dueAmountPaisa)
            } else {
                ""
            },
        )
    }

    var nameError by remember { mutableStateOf<DialogActionError?>(null) }
    var phoneError by remember { mutableStateOf<DialogActionError?>(null) }
    var dueError by remember { mutableStateOf<DialogActionError?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(
                    if (isEditMode) {
                        R.string.dialog_edit_customer_title
                    } else {
                        R.string.dialog_add_customer_title
                    },
                ),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text(stringResource(R.string.label_customer_name)) },
                    placeholder = { Text(stringResource(R.string.placeholder_customer_name)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Person, contentDescription = null)
                    },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err.toLocalizedMessage()) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        phoneError = null
                    },
                    label = { Text(stringResource(R.string.label_mobile_number)) },
                    placeholder = { Text(stringResource(R.string.placeholder_mobile_number)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Phone, contentDescription = null)
                    },
                    isError = phoneError != null,
                    supportingText = phoneError?.let { err -> { Text(err.toLocalizedMessage()) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input"),
                )

                OutlinedTextField(
                    value = dueText,
                    onValueChange = {
                        dueText = it
                        dueError = null
                    },
                    label = {
                        Text(
                            stringResource(
                                if (isEditMode) {
                                    R.string.label_current_due_edit
                                } else {
                                    R.string.label_initial_due
                                },
                            ),
                        )
                    },
                    placeholder = { Text(stringResource(R.string.placeholder_amount)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                        )
                    },
                    prefix = {
                        Text(
                            text = "${stringResource(R.string.taka_symbol)} ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    isError = dueError != null,
                    supportingText = dueError?.let { err -> { Text(err.toLocalizedMessage()) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_due_input"),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(name, phone, dueText) { nErr, pErr, dErr ->
                        nameError = nErr
                        phoneError = pErr
                        dueError = dErr
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("dialog_save_customer_button"),
            ) {
                Text(
                    stringResource(
                        if (isEditMode) R.string.btn_update else R.string.btn_save,
                    ),
                )
            }
        },
    )
}

@Composable
fun AddDueDialog(
    customer: CustomerEntity,
    onDismiss: () -> Unit,
    onConfirm: (amountText: String, onValidationError: (DialogActionError) -> Unit) -> Unit,
) {
    var amountText by rememberSaveable(customer.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<DialogActionError?>(null) }

    val parsedAmount = remember(amountText) { BengaliFormat.parseTakaToPaisa(amountText) }
    val previewNewDue = remember(customer.dueAmountPaisa, parsedAmount) {
        if (parsedAmount != null && parsedAmount > 0L &&
            customer.dueAmountPaisa <= BengaliFormat.MAX_AMOUNT_PAISA - parsedAmount
        ) {
            customer.dueAmountPaisa + parsedAmount
        } else {
            customer.dueAmountPaisa
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.dialog_add_due_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BalancePreviewRow(
                            label = stringResource(R.string.preview_current_due),
                            amount = BengaliFormat.formatTaka(customer.dueAmountPaisa),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                        )
                        BalancePreviewRow(
                            label = stringResource(R.string.preview_new_due),
                            amount = BengaliFormat.formatTaka(previewNewDue),
                            valueColor = MaterialTheme.colorScheme.tertiary,
                            bold = true,
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        error = null
                    },
                    label = { Text(stringResource(R.string.label_add_due_amount)) },
                    placeholder = { Text(stringResource(R.string.placeholder_amount)) },
                    prefix = {
                        Text(
                            text = "${stringResource(R.string.taka_symbol)} ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    },
                    isError = error != null,
                    supportingText = error?.let { err -> { Text(err.toLocalizedMessage()) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_due_amount_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickAmountChip(
                        label = stringResource(R.string.quick_amount_100),
                        onClick = {
                            amountText = BengaliFormat.formatPaisaForEdit(
                                (parsedAmount?.takeIf { it > 0 } ?: 0L) + 100_00L,
                            )
                            error = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickAmountChip(
                        label = stringResource(R.string.quick_amount_500),
                        onClick = {
                            amountText = BengaliFormat.formatPaisaForEdit(
                                (parsedAmount?.takeIf { it > 0 } ?: 0L) + 500_00L,
                            )
                            error = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickAmountChip(
                        label = stringResource(R.string.quick_amount_1000),
                        onClick = {
                            amountText = BengaliFormat.formatPaisaForEdit(
                                (parsedAmount?.takeIf { it > 0 } ?: 0L) + 1000_00L,
                            )
                            error = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(amountText) { err -> error = err }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
                modifier = Modifier.testTag("dialog_confirm_due_button"),
            ) {
                Text(stringResource(R.string.btn_confirm_due))
            }
        },
    )
}

@Composable
fun ReceivePaymentDialog(
    customer: CustomerEntity,
    onDismiss: () -> Unit,
    onConfirm: (amountText: String, onValidationError: (DialogActionError) -> Unit) -> Unit,
) {
    var amountText by rememberSaveable(customer.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<DialogActionError?>(null) }

    val parsedAmount = remember(amountText) { BengaliFormat.parseTakaToPaisa(amountText) }
    val previewRemaining = remember(customer.dueAmountPaisa, parsedAmount) {
        if (parsedAmount != null && parsedAmount > 0L) {
            (customer.dueAmountPaisa - parsedAmount).coerceAtLeast(0L)
        } else {
            customer.dueAmountPaisa
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.dialog_receive_payment_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BalancePreviewRow(
                            label = stringResource(R.string.preview_current_due),
                            amount = BengaliFormat.formatTaka(customer.dueAmountPaisa),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                        )
                        BalancePreviewRow(
                            label = stringResource(R.string.preview_remaining_due),
                            amount = BengaliFormat.formatTaka(previewRemaining),
                            valueColor = if (previewRemaining == 0L) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                            bold = true,
                        )
                    }
                }

                if (customer.dueAmountPaisa <= 0L) {
                    Text(
                        text = stringResource(R.string.no_due_to_collect),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            error = null
                        },
                        label = { Text(stringResource(R.string.label_payment_amount)) },
                        placeholder = { Text(stringResource(R.string.placeholder_amount)) },
                        prefix = {
                            Text(
                                text = "${stringResource(R.string.taka_symbol)} ",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        isError = error != null,
                        supportingText = error?.let { err -> { Text(err.toLocalizedMessage()) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_amount_input"),
                    )

                    FilledTonalButton(
                        onClick = {
                            amountText = BengaliFormat.formatPaisaForEdit(customer.dueAmountPaisa)
                            error = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("full_payment_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.btn_full_payment,
                                BengaliFormat.formatTaka(customer.dueAmountPaisa),
                            ),
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(amountText) { err -> error = err }
                },
                enabled = customer.dueAmountPaisa > 0L,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("dialog_confirm_payment_button"),
            ) {
                Text(stringResource(R.string.btn_confirm_payment))
            }
        },
    )
}

@Composable
fun DeleteCustomerDialog(
    customer: CustomerEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val message = if (customer.dueAmountPaisa > 0L) {
        stringResource(
            R.string.dialog_delete_message,
            customer.name,
            BengaliFormat.formatTaka(customer.dueAmountPaisa),
        )
    } else {
        stringResource(R.string.dialog_delete_message_no_due, customer.name)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dialog_delete_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("dialog_cancel_delete_button"),
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("dialog_confirm_delete_button"),
            ) {
                Text(stringResource(R.string.btn_delete))
            }
        },
    )
}

@Composable
private fun BalancePreviewRow(
    label: String,
    amount: String,
    valueColor: androidx.compose.ui.graphics.Color,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = amount,
            style = if (bold) {
                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            },
            color = valueColor,
        )
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SuggestionChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        },
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    )
}
