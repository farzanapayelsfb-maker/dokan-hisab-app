package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AddDueDialog
import com.example.ui.components.CustomerCard
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.DeleteCustomerDialog
import com.example.ui.components.EmptyCustomersState
import com.example.ui.components.EmptyDueFilterState
import com.example.ui.components.EmptySearchState
import com.example.ui.components.ReceivePaymentDialog
import com.example.ui.components.SummaryHeroHeader
import com.example.util.BengaliFormat

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeDialog by viewModel.activeDialog.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            val message = when (event) {
                is SnackbarMessage.CustomerAdded -> context.getString(
                    R.string.msg_customer_added,
                    event.name,
                )
                is SnackbarMessage.CustomerUpdated -> context.getString(
                    R.string.msg_customer_updated,
                    event.name,
                )
                is SnackbarMessage.CustomerDeleted -> context.getString(
                    R.string.msg_customer_deleted,
                    event.name,
                )
                is SnackbarMessage.DueAdded -> context.getString(
                    R.string.msg_due_added,
                    BengaliFormat.formatTaka(event.amountPaisa),
                )
                is SnackbarMessage.PaymentReceived -> {
                    if (event.clearedAll) {
                        context.getString(R.string.msg_payment_cleared)
                    } else {
                        context.getString(
                            R.string.msg_payment_received,
                            BengaliFormat.formatTaka(event.amountPaisa),
                        )
                    }
                }
                SnackbarMessage.SaveError -> context.getString(R.string.error_generic_save)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::openAddCustomerDialog,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.fab_add_customer),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                modifier = Modifier.testTag("fab_add_customer"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (val state = uiState) {
                HomeUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is HomeUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.error_loading_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = viewModel::retry) {
                            Text(stringResource(R.string.btn_retry))
                        }
                    }
                }

                is HomeUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxSize()
                            .testTag("customer_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Brand App Header
                        item(key = "brand_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.app_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // Total Outstanding Due Hero Summary
                        item(key = "summary_hero") {
                            SummaryHeroHeader(
                                totalDuePaisa = state.totalDuePaisa,
                                totalCustomerCount = state.totalCustomerCount,
                                customersWithDueCount = state.customersWithDueCount,
                            )
                        }

                        // Show Search & Filters whenever there is at least one customer
                        if (state.totalCustomerCount > 0) {
                            item(key = "search_bar") {
                                OutlinedTextField(
                                    value = state.searchQuery,
                                    onValueChange = viewModel::onSearchQueryChange,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.search_customers_placeholder),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    trailingIcon = {
                                        if (state.searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = viewModel::onClearSearch,
                                                modifier = Modifier.testTag("clear_search_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = stringResource(
                                                        R.string.clear_search_cd,
                                                    ),
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("search_customer_input"),
                                )
                            }

                            item(key = "filter_chips") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.customers_section_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )

                                    FilterChip(
                                        selected = state.filter == CustomerFilter.ALL,
                                        onClick = { viewModel.onFilterChange(CustomerFilter.ALL) },
                                        label = {
                                            Text(
                                                text = stringResource(
                                                    R.string.filter_all,
                                                    BengaliFormat.formatCount(state.totalCustomerCount),
                                                ),
                                                maxLines = 1,
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier.testTag("filter_all_chip"),
                                    )

                                    FilterChip(
                                        selected = state.filter == CustomerFilter.WITH_DUE,
                                        onClick = {
                                            viewModel.onFilterChange(CustomerFilter.WITH_DUE)
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(
                                                    R.string.filter_with_due,
                                                    BengaliFormat.formatCount(
                                                        state.customersWithDueCount,
                                                    ),
                                                ),
                                                maxLines = 1,
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        ),
                                        modifier = Modifier.testTag("filter_due_chip"),
                                    )
                                }
                            }
                        }

                        // Empty States or Customer Cards
                        when {
                            state.totalCustomerCount == 0 -> {
                                item(key = "empty_customers") {
                                    EmptyCustomersState(
                                        onAddCustomer = viewModel::openAddCustomerDialog,
                                    )
                                }
                            }

                            state.customers.isEmpty() && state.searchQuery.isNotBlank() -> {
                                item(key = "empty_search") {
                                    EmptySearchState(
                                        query = state.searchQuery.trim(),
                                        onClearSearch = viewModel::onClearSearch,
                                    )
                                }
                            }

                            state.customers.isEmpty() && state.filter == CustomerFilter.WITH_DUE -> {
                                item(key = "empty_due_filter") {
                                    EmptyDueFilterState(
                                        onShowAll = { viewModel.onFilterChange(CustomerFilter.ALL) },
                                    )
                                }
                            }

                            else -> {
                                items(
                                    items = state.customers,
                                    key = { it.id },
                                ) { customer ->
                                    CustomerCard(
                                        customer = customer,
                                        onAddDue = { viewModel.openAddDueDialog(customer) },
                                        onReceivePayment = {
                                            viewModel.openReceivePaymentDialog(customer)
                                        },
                                        onEdit = { viewModel.openEditCustomerDialog(customer) },
                                        onDelete = { viewModel.openDeleteDialog(customer) },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Active Modal Dialogs
    when (val dialog = activeDialog) {
        ActiveDialog.None -> Unit

        ActiveDialog.AddCustomer -> {
            CustomerFormDialog(
                initialCustomer = null,
                onDismiss = viewModel::dismissDialog,
                onSubmit = { name, phone, dueText, onValidationError ->
                    viewModel.validateAndAddCustomer(
                        name = name,
                        phone = phone,
                        initialDueText = dueText,
                        onValidationError = onValidationError,
                    )
                },
            )
        }

        is ActiveDialog.EditCustomer -> {
            CustomerFormDialog(
                initialCustomer = dialog.customer,
                onDismiss = viewModel::dismissDialog,
                onSubmit = { name, phone, dueText, onValidationError ->
                    viewModel.validateAndUpdateCustomer(
                        customer = dialog.customer,
                        name = name,
                        phone = phone,
                        dueText = dueText,
                        onValidationError = onValidationError,
                    )
                },
            )
        }

        is ActiveDialog.AddDue -> {
            AddDueDialog(
                customer = dialog.customer,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { amountText, onValidationError ->
                    viewModel.validateAndAddDue(
                        customer = dialog.customer,
                        amountText = amountText,
                        onValidationError = onValidationError,
                    )
                },
            )
        }

        is ActiveDialog.ReceivePayment -> {
            ReceivePaymentDialog(
                customer = dialog.customer,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { amountText, onValidationError ->
                    viewModel.validateAndReceivePayment(
                        customer = dialog.customer,
                        amountText = amountText,
                        onValidationError = onValidationError,
                    )
                },
            )
        }

        is ActiveDialog.DeleteCustomer -> {
            DeleteCustomerDialog(
                customer = dialog.customer,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { viewModel.confirmDeleteCustomer(dialog.customer) },
            )
        }
    }
}
