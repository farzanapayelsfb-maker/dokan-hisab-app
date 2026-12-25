package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.BalanceOperationResult
import com.example.data.repository.RoomCustomerRepository
import com.example.ui.HomeScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.AmarDokanHisabTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AmarDokanHisabRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomCustomerRepository
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomCustomerRepository(database.customerDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name resource is in bengali`() {
        assertEquals("আমার দোকান হিসাব", context.getString(R.string.app_name))
    }

    @Test
    fun `room repository accurately calculates dues and blocks overpayment`() = runBlocking {
        val id = repository.addCustomer(
            name = "করিম মিয়া",
            phone = "01711223344",
            initialDuePaisa = 500_00L,
        )
        assertTrue(id > 0L)

        // Add due: 500 + 250 = 750
        val addResult = repository.addDue(id, 250_00L)
        assertEquals(BalanceOperationResult.Success(750_00L), addResult)

        // Attempt overpayment: 800 > 750 must fail and keep balance intact
        val overpay = repository.receivePayment(id, 800_00L)
        assertEquals(BalanceOperationResult.ExceedsCurrentDue(750_00L), overpay)

        // Partial payment: 750 - 300 = 450
        val payResult = repository.receivePayment(id, 300_00L)
        assertEquals(BalanceOperationResult.Success(450_00L), payResult)

        val customersAfterPayment = repository.customers.first()
        assertEquals(1, customersAfterPayment.size)
        assertEquals(450_00L, customersAfterPayment.first().dueAmountPaisa)

        // Edit customer details
        val updated = repository.updateCustomer(
            id = id,
            name = "করিম সাহেব",
            phone = "01799887766",
            dueAmountPaisa = 400_00L,
        )
        assertTrue(updated)

        val afterEdit = repository.customers.first().first()
        assertEquals("করিম সাহেব", afterEdit.name)
        assertEquals("01799887766", afterEdit.phone)
        assertEquals(400_00L, afterEdit.dueAmountPaisa)

        // Delete customer
        assertTrue(repository.deleteCustomer(afterEdit))
        assertTrue(repository.customers.first().isEmpty())
    }

    @Test
    fun `full customer due management UI flow works in bengali`() {
        val viewModel = MainViewModel(repository)

        composeTestRule.setContent {
            AmarDokanHisabTheme {
                HomeScreen(viewModel = viewModel)
            }
        }

        // Wait for initial empty state from Room Flow
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("empty_customers_state")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("total_due_amount").assertIsDisplayed()

        // 1. Add customer with initial due
        composeTestRule.onNodeWithTag("fab_add_customer").performClick()
        composeTestRule.waitForIdle()

        // Verify validation blocks empty save
        composeTestRule.onNodeWithTag("dialog_save_customer_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(context.getString(R.string.error_name_required))
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("customer_name_input").performTextInput("করিম মিয়া")
        composeTestRule.onNodeWithTag("customer_phone_input").performTextInput("০১৭১১২২৩৩৪৪")
        composeTestRule.onNodeWithTag("customer_due_input").performTextInput("৫০০")
        composeTestRule.onNodeWithTag("dialog_save_customer_button").performClick()

        val customerId = runBlocking { repository.customers.first { it.isNotEmpty() }.first().id }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("search_customer_input")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("customer_list")
            .performScrollToNode(hasTestTag("customer_card_$customerId"))
        composeTestRule.onNodeWithTag("customer_card_$customerId").assertIsDisplayed()
        composeTestRule.onNodeWithText("করিম মিয়া").assertIsDisplayed()

        // 2. Add due (২৫০) -> total should become ৳ ৭৫০
        composeTestRule.onNodeWithTag("add_due_button_$customerId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_due_amount_input").performTextInput("২৫০")
        composeTestRule.onNodeWithTag("dialog_confirm_due_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("৳ ৭৫০")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Receive payment (৩০০) -> remaining should become ৳ ৪৫০
        composeTestRule.onNodeWithTag("receive_payment_button_$customerId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_amount_input").performTextInput("৩০০")
        composeTestRule.onNodeWithTag("dialog_confirm_payment_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("৳ ৪৫০")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // 4. Search non-matching name -> empty search state
        composeTestRule.onNodeWithTag("customer_list")
            .performScrollToNode(hasTestTag("search_customer_input"))
        composeTestRule.onNodeWithTag("search_customer_input").performTextInput("রহিম")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("empty_search_state")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("clear_search_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("empty_search_state")
                .fetchSemanticsNodes().isEmpty()
        }

        // 5. Edit customer name
        composeTestRule.onNodeWithTag("customer_list")
            .performScrollToNode(hasTestTag("customer_card_$customerId"))
        composeTestRule.onNodeWithTag("edit_customer_button_$customerId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customer_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("customer_name_input").performTextInput("করিম সাহেব")
        composeTestRule.onNodeWithTag("dialog_save_customer_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("করিম সাহেব")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // 6. Delete customer via confirmation dialog
        composeTestRule.onNodeWithTag("customer_list")
            .performScrollToNode(hasTestTag("customer_card_$customerId"))
        composeTestRule.onNodeWithTag("delete_customer_button_$customerId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_confirm_delete_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("empty_customers_state")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
